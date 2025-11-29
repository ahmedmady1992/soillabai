package com.example.soillab.permeability

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.permeability.repo.PermeabilityRepository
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
import kotlin.math.log10

// --- حالة واجهة النفاذية ---
data class PermeabilityUiState(
    val testInfo: TestInfo = TestInfo(),
    val testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,

    // --- مدخلات Constant Head (ASTM D2434) ---
    val constHeadSampleLength: String = "", // L (cm)
    val constHeadSampleArea: String = "", // A (cm²)
    val constHeadHeadDiff: String = "", // h (cm)
    val constHeadTime: String = "", // t (sec)
    val constHeadQuantity: String = "", // Q (cm³)

    // --- مدخلات Falling Head (ASTM D5084) ---
    val fallHeadSampleLength: String = "", // L (cm)
    val fallHeadSampleArea: String = "", // A (cm²)
    val fallHeadStandpipeArea: String = "", // a (cm²)
    val fallHeadInitialHead: String = "", // h1 (cm)
    val fallHeadFinalHead: String = "", // h2 (cm)
    val fallHeadTime: String = "", // t (sec)

    // --- النتائج والحالة العامة ---
    val permeabilityResult: Double? = null, // K (cm/s)
    val isCalculated: Boolean = false,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // الجسّة المرتبطة
)

@HiltViewModel
class PermeabilityViewModel @Inject constructor(
    private val permeabilityRepository: PermeabilityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // استقبال المعاملات من الـ Navigation
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(PermeabilityUiState())
    val uiState: StateFlow<PermeabilityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // Event لطلب فتح نافذة اختيار الجسّة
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
            // محاولة جلب بيانات الجسة لتعبئة الهيدر تلقائياً
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null

            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    )
                )
            }
        }
    }

    fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = permeabilityRepository.getReportById(reportId)
            if (report != null) {
                // جلب الجسّة المرتبطة إذا وجدت
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        // تعبئة بيانات Constant Head
                        constHeadSampleLength = report.data.constHeadSampleLength,
                        constHeadSampleArea = report.data.constHeadSampleArea,
                        constHeadHeadDiff = report.data.constHeadHeadDiff,
                        constHeadTime = report.data.constHeadTime,
                        constHeadQuantity = report.data.constHeadQuantity,
                        // تعبئة بيانات Falling Head
                        fallHeadSampleLength = report.data.fallHeadSampleLength,
                        fallHeadSampleArea = report.data.fallHeadSampleArea,
                        fallHeadStandpipeArea = report.data.fallHeadStandpipeArea,
                        fallHeadInitialHead = report.data.fallHeadInitialHead,
                        fallHeadFinalHead = report.data.fallHeadFinalHead,
                        fallHeadTime = report.data.fallHeadTime,
                        // النتائج
                        permeabilityResult = report.result?.permeability,
                        isCalculated = report.result != null,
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

    // --- دوال تحديث الحالة ---

    fun onTestInfoChange(newInfo: TestInfo) {
        val currentBorehole = _uiState.value.selectedBorehole
        if (currentBorehole != null) {
            // منع تغيير اسم الجسة يدوياً إذا كانت مرتبطة
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = currentBorehole.name)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onTestTypeChange(type: PermeabilityTestType) {
        _uiState.update { it.copy(testType = type, isCalculated = false, permeabilityResult = null) }
        // لا نقوم بمسح البيانات بالكامل لتسهيل التبديل، فقط النتيجة
    }

    // تحديث مدخلات Constant Head
    fun onConstHeadInputChanged(
        l: String = _uiState.value.constHeadSampleLength,
        a: String = _uiState.value.constHeadSampleArea,
        h: String = _uiState.value.constHeadHeadDiff,
        t: String = _uiState.value.constHeadTime,
        q: String = _uiState.value.constHeadQuantity,
    ) {
        _uiState.update {
            it.copy(
                constHeadSampleLength = l,
                constHeadSampleArea = a,
                constHeadHeadDiff = h,
                constHeadTime = t,
                constHeadQuantity = q,
                isCalculated = false,
                permeabilityResult = null
            )
        }
    }

    // تحديث مدخلات Falling Head
    fun onFallHeadInputChanged(
        l: String = _uiState.value.fallHeadSampleLength,
        a: String = _uiState.value.fallHeadSampleArea,
        a_pipe: String = _uiState.value.fallHeadStandpipeArea,
        h1: String = _uiState.value.fallHeadInitialHead,
        h2: String = _uiState.value.fallHeadFinalHead,
        t: String = _uiState.value.fallHeadTime,
    ) {
        _uiState.update {
            it.copy(
                fallHeadSampleLength = l,
                fallHeadSampleArea = a,
                fallHeadStandpipeArea = a_pipe,
                fallHeadInitialHead = h1,
                fallHeadFinalHead = h2,
                fallHeadTime = t,
                isCalculated = false,
                permeabilityResult = null
            )
        }
    }

    // --- الحساب ---
    fun calculatePermeability() {
        val state = _uiState.value
        var resultK: Double? = null

        // استخدام المنطق الموجود في PermeabilityLogic (مضمن هنا للتبسيط أو استدعاؤه)
        if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
            // K = (Q * L) / (A * h * t)
            val q = state.constHeadQuantity.toDoubleOrNull()
            val l = state.constHeadSampleLength.toDoubleOrNull()
            val a = state.constHeadSampleArea.toDoubleOrNull()
            val h = state.constHeadHeadDiff.toDoubleOrNull()
            val t = state.constHeadTime.toDoubleOrNull()

            if (q != null && l != null && a != null && h != null && t != null && a > 0 && h > 0 && t > 0) {
                resultK = (q * l) / (a * h * t)
            }
        } else {
            // K = 2.303 * (a * L) / (A * t) * log10(h1 / h2)
            val a_pipe = state.fallHeadStandpipeArea.toDoubleOrNull()
            val l = state.fallHeadSampleLength.toDoubleOrNull()
            val a = state.fallHeadSampleArea.toDoubleOrNull()
            val t = state.fallHeadTime.toDoubleOrNull()
            val h1 = state.fallHeadInitialHead.toDoubleOrNull()
            val h2 = state.fallHeadFinalHead.toDoubleOrNull()

            if (a_pipe != null && l != null && a != null && t != null && h1 != null && h2 != null && a > 0 && t > 0 && h2 > 0 && h1 > h2) {
                resultK = 2.303 * (a_pipe * l) / (a * t) * log10(h1 / h2)
            }
        }

        if (resultK != null) {
            _uiState.update {
                it.copy(permeabilityResult = resultK, isCalculated = true)
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(isCalculated = false, permeabilityResult = null) }
        }
    }

    // --- الحفظ والمسح ---

    fun saveReport() {
        val state = _uiState.value

        // التحقق من الحساب
        if (!state.isCalculated || state.permeabilityResult == null) {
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

        val linkedBoreholeId = state.selectedBorehole?.id ?: boreholeId // استخدام الـ ID الممرر كاحتياطي

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportData = PermeabilityData(
                    constHeadSampleLength = state.constHeadSampleLength,
                    constHeadSampleArea = state.constHeadSampleArea,
                    constHeadHeadDiff = state.constHeadHeadDiff,
                    constHeadTime = state.constHeadTime,
                    constHeadQuantity = state.constHeadQuantity,
                    fallHeadSampleLength = state.fallHeadSampleLength,
                    fallHeadSampleArea = state.fallHeadSampleArea,
                    fallHeadStandpipeArea = state.fallHeadStandpipeArea,
                    fallHeadInitialHead = state.fallHeadInitialHead,
                    fallHeadFinalHead = state.fallHeadFinalHead,
                    fallHeadTime = state.fallHeadTime
                )

                val result = PermeabilityResult(permeability = state.permeabilityResult)

                val report = PermeabilityReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    data = reportData,
                    result = result
                )

                permeabilityRepository.saveReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "K: ${String.format(Locale.US, "%.2E", state.permeabilityResult)} cm/s"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.PERMEABILITY,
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
        _uiState.update {
            // الاحتفاظ ببيانات الجسّة ومعلومات الاختبار الأساسية
            it.copy(
                constHeadSampleLength = "", constHeadSampleArea = "", constHeadHeadDiff = "", constHeadTime = "", constHeadQuantity = "",
                fallHeadSampleLength = "", fallHeadSampleArea = "", fallHeadStandpipeArea = "", fallHeadInitialHead = "", fallHeadFinalHead = "", fallHeadTime = "",
                permeabilityResult = null, isCalculated = false, currentReportId = null
            )
        }
    }

    // --- إدارة ربط الجسّة ---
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