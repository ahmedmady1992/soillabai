package com.example.soillab.hydrometer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.hydrometer.repo.HydrometerRepository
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
import java.util.UUID
import javax.inject.Inject

// حالة واجهة المستخدم لاختبار الهيدروميتر
data class HydrometerUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: HydrometerData = HydrometerData(),
    val result: HydrometerResult? = null,
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class HydrometerViewModel @Inject constructor(
    private val hydrometerRepository: HydrometerRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // استقبال المعاملات من الـ Navigation
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(HydrometerUiState())
    val uiState: StateFlow<HydrometerUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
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
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = hydrometerRepository.getReportById(reportId)
            if (report != null) {
                // جلب الجسّة المرتبطة إذا وجدت
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false,
                        isCalculated = report.result != null
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- دوال تحديث الحالة ---

    fun onTestInfoChange(newInfo: TestInfo) {
        val currentBorehole = _uiState.value.selectedBorehole
        if (currentBorehole != null) {
            // منع تغيير اسم الجسة يدوياً إذا كانت مرتبطة
            _uiState.update {
                it.copy(testInfo = newInfo.copy(boreholeNo = currentBorehole.name))
            }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    // دالة شاملة لتحديث أي قيمة في HydrometerData
    fun onDataChange(newData: HydrometerData) {
        _uiState.update { it.copy(data = newData, result = null, isCalculated = false) }
    }

    // --- وظائف لإدارة قائمة القراءات الديناميكية ---

    fun addReading() {
        _uiState.update { state ->
            val newList = state.data.hydrometerReadings.toMutableList()
            newList.add(HydrometerReadingPoint())
            state.copy(data = state.data.copy(hydrometerReadings = newList))
        }
    }

    fun removeReading(id: Int) {
        _uiState.update { state ->
            val newList = state.data.hydrometerReadings.filterNot { it.id == id }
            state.copy(data = state.data.copy(hydrometerReadings = newList))
        }
    }

    fun onReadingChanged(id: Int, time: String, reading: String, temp: String) {
        _uiState.update { state ->
            val newList = state.data.hydrometerReadings.map { r ->
                if (r.id == id) {
                    r.copy(elapsedTime = time, hydrometerReading = reading, temperature = temp)
                } else {
                    r
                }
            }
            state.copy(data = state.data.copy(hydrometerReadings = newList))
        }
    }

    // --- الوظيفة الأساسية للحساب ---

    fun calculateResults() {
        val state = _uiState.value
        val result = HydrometerCalculator.calculate(state.data)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null, isCalculated = false) }
        } else {
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    // --- الحفظ والمسح ---

    fun saveReport() {
        val state = _uiState.value

        // التحقق من النتائج
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        // التحقق من الربط بجسّة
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
                val report = HydrometerReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )
                hydrometerRepository.saveReport(report)

                // 2. حفظ الملخص [New]
                // نحاول استخراج نسبة المار لأصغر قطر
                val lastPoint = state.result.hydrometerResultPoints.lastOrNull()
                val summaryText = if (lastPoint != null) {
                    "Finer: ${String.format("%.1f", lastPoint.percentFiner)}% @ ${String.format("%.4f", lastPoint.particleDiameter)}mm"
                } else {
                    "Hydrometer Analysis Complete"
                }

                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.HYDROMETER,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun clearData() {
        // إعادة تعيين مع الحفاظ على معلومات الربط
        _uiState.update {
            it.copy(
                data = HydrometerData(),
                result = null,
                isCalculated = false,
                testInfo = it.testInfo.copy( // الاحتفاظ بـ boreholeNo إذا كان مربوطاً
                    sampleNo = "",
                    sampleDescription = "",
                    testedBy = "",
                    checkedBy = ""
                )
            )
        }
    }

    // --- إدارة ربط الجسّة ---

    fun requestBoreholeLink() {
        viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.name, sampleNo = "")
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "", sampleNo = "")
            )
        }
    }
}