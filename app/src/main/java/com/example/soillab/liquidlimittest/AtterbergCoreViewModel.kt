package com.example.soillab.liquidlimittest

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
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
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

// --- حالة واجهة أتربرج ---
data class AtterbergUiState(
    val llSamples: List<LiquidLimitSample> = emptyList(),
    val plSamples: List<PlasticLimitSample> = emptyList(),
    val llSampleInput: LiquidLimitSample = LiquidLimitSample(),
    val plSampleInput: PlasticLimitSample = PlasticLimitSample(),
    val testInfo: TestInfo = TestInfo(),
    val calculationResult: CalculationResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class AtterbergCoreViewModel @Inject constructor(
    private val atterbergRepository: AtterbergRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New] تم حقن DAO للتعامل مع الملخصات
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // استقبال المعاملات من الـ Navigation
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(AtterbergUiState())
    val uiState: StateFlow<AtterbergUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    // أدوات مساعدة
    private val validator = AISoilDataValidator()
    private val classifier = AdvancedSoilClassifier()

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
                    )
                )
            }
        }
    }

    fun loadReportForEditing(reportId: String?) {
        if (reportId.isNullOrBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = atterbergRepository.getReportById(reportId)
            if (report != null) {
                // جلب الجسّة المرتبطة إذا وجدت
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        llSamples = report.llSamples,
                        plSamples = report.plSamples,
                        calculationResult = report.calculationResult,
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

    fun onLLBlowsChange(blows: String) {
        _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(blows = blows)) }
    }

    fun onLLWaterContentChange(wc: String) {
        _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(waterContent = wc)) }
    }

    fun onPLWaterContentChange(wc: String) {
        _uiState.update { it.copy(plSampleInput = it.plSampleInput.copy(waterContent = wc)) }
    }

    // --- إضافة وحذف العينات ---

    fun addLLSample() {
        val validation = validator.validateLiquidLimitSample(_uiState.value.llSampleInput)
        if (validation.isValid) {
            _uiState.update {
                val newId = (it.llSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = it.llSamples + it.llSampleInput.copy(id = newId)
                it.copy(
                    llSamples = newList.sortedBy { s -> s.blows.toIntOrNull() ?: Int.MAX_VALUE },
                    llSampleInput = LiquidLimitSample()
                )
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removeLLSample(sample: LiquidLimitSample) {
        _uiState.update { it.copy(llSamples = it.llSamples - sample, calculationResult = null) }
    }

    fun addPLSample() {
        val validation = validator.validatePlasticLimitSample(_uiState.value.plSampleInput)
        if (validation.isValid) {
            _uiState.update {
                val newId = (it.plSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = it.plSamples + it.plSampleInput.copy(id = newId)
                it.copy(plSamples = newList, plSampleInput = PlasticLimitSample())
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removePLSample(sample: PlasticLimitSample) {
        _uiState.update { it.copy(plSamples = it.plSamples - sample, calculationResult = null) }
    }

    // --- الحسابات ---

    fun computeResults() {
        val llData = _uiState.value.llSamples
        val plData = _uiState.value.plSamples

        if (llData.isEmpty() || plData.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_add_ll_pl_samples) }
            return
        }

        val plValue = plData.mapNotNull { it.waterContent.toFloatOrNull() }.average().toFloat()
        if(plValue.isNaN() || plValue <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_pl_values) }
            return
        }

        var ll: Float? = null
        var bestFitLineDataPoints: List<DataPoint> = emptyList()
        var correlationCoefficient: Float? = null
        var calculationMethod = ""

        // حساب حد السيولة
        if (llData.size == 1) {
            val sample = llData.first()
            val n = sample.blows.toIntOrNull()
            val w = sample.waterContent.toFloatOrNull()
            if (n != null && w != null && n > 0 && w > 0) {
                ll = w * (n / 25.0).pow(0.121).toFloat()
                calculationMethod = "One-Point Method (ASTM D4318)"
            } else {
                viewModelScope.launch { _userMessage.emit(R.string.error_invalid_ll_values) }
                return
            }
        } else {
            // Multi-point method (Regression)
            val points = llData.mapNotNull {
                val blows = it.blows.toFloatOrNull()
                val wc = it.waterContent.toFloatOrNull()
                if (blows != null && blows > 0 && wc != null) Pair(log10(blows), wc) else null
            }

            if (points.size >= 2) {
                val (slope, intercept, rSquared) = linearRegression(points)
                if (!slope.isNaN() && !intercept.isNaN() && slope < 0) {
                    ll = (slope * log10(25f)) + intercept

                    val wcAt10 = (slope * log10(10f)) + intercept
                    val wcAt40 = (slope * log10(40f)) + intercept
                    bestFitLineDataPoints = listOf(
                        DataPoint(blows = 10f, waterContent = wcAt10),
                        DataPoint(blows = 40f, waterContent = wcAt40)
                    )
                    correlationCoefficient = rSquared
                    calculationMethod = "Multi-Point Method (ASTM D4318)"
                } else {
                    viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
                    return
                }
            } else {
                viewModelScope.launch { _userMessage.emit(R.string.error_at_least_two_points) }
                return
            }
        }

        if (ll == null) return

        val pi = (ll - plValue).coerceAtLeast(0f)

        // إنشاء كائن النتيجة
        val initialResult = CalculationResult(
            liquidLimit = ll,
            plasticLimit = plValue,
            plasticityIndex = pi,
            points = llData.mapNotNull {
                val b = it.blows.toFloatOrNull()
                val w = it.waterContent.toFloatOrNull()
                if (b != null && w != null) DataPoint(b, w) else null
            },
            bestFitLine = bestFitLineDataPoints,
            isNonPlastic = pi <= 0,
            correlationCoefficient = correlationCoefficient,
            calculationMethod = calculationMethod
        )

        // تصنيف التربة
        val aLine = 0.73f * (ll - 20f)
        val isAboveALine = pi > aLine

        val uscsSymbol = if (pi <= 0) {
            "ML"
        } else if (ll < 50) {
            if (isAboveALine && pi > 7) "CL"
            else if (!isAboveALine || pi < 4) "ML"
            else "CL-ML"
        } else {
            if (isAboveALine) "CH" else "MH"
        }

        val classification = classifier.classifySoilAdvanced(
            ll = initialResult.liquidLimit,
            pl = initialResult.plasticLimit,
            pi = initialResult.plasticityIndex,
            uscsSymbol = uscsSymbol,
            correlation = correlationCoefficient,
            numPoints = llData.size
        )

        _uiState.update {
            it.copy(
                calculationResult = initialResult.copy(
                    soilClassification = classification.basicClassification.symbol,
                    advancedAnalysis = classification
                )
            )
        }
    }

    private fun linearRegression(points: List<Pair<Float, Float>>): Triple<Float, Float, Float> {
        val n = points.size.toDouble()
        if (n < 2) return Triple(Float.NaN, Float.NaN, Float.NaN)

        val sumX = points.sumOf { it.first.toDouble() }
        val sumY = points.sumOf { it.second.toDouble() }
        val sumXY = points.sumOf { (it.first * it.second).toDouble() }
        val sumX2 = points.sumOf { it.first.pow(2).toDouble() }
        val sumY2 = points.sumOf { it.second.pow(2).toDouble() }

        val denominator = (n * sumX2 - sumX * sumX)
        if (abs(denominator) < 1e-9) return Triple(Float.NaN, Float.NaN, Float.NaN)

        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n

        val ssr = points.sumOf { (it.second - (slope * it.first + intercept)).pow(2).toDouble() }
        val sst = sumY2 - (sumY * sumY) / n
        val rSquared = if (sst > 1e-9) 1.0 - (ssr / sst) else 1.0

        return Triple(slope.toFloat(), intercept.toFloat(), rSquared.toFloat())
    }

    // --- الحفظ والتحميل ---

    fun saveReport() {
        val state = _uiState.value

        if (state.calculationResult == null) {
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

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. حفظ التقرير التفصيلي
                val report = AtterbergReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    llSamples = state.llSamples,
                    plSamples = state.plSamples,
                    calculationResult = state.calculationResult
                )

                atterbergRepository.saveReport(report)

                // 2. حفظ الملخص في الجدول الجديد [Critical Update]
                // يتم إنشاء نص الملخص لعرضه في شاشة تفاصيل الجسّة
                val result = state.calculationResult
                val summaryText = "LL: %.1f%%, PL: %.1f%%, PI: %.1f%% (%s)".format(
                    result.liquidLimit,
                    result.plasticLimit,
                    result.plasticityIndex,
                    result.soilClassification ?: "N/A"
                )

                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.ATTERBERG_LIMITS_TEST.name, // الربط الصحيح مع Enum الشاشة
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

    fun loadExampleData() {
        viewModelScope.launch {
            val example = AtterbergExampleDataGenerator.generate()
            val description = when (example.descriptionResId) {
                R.string.example_desc_cl -> "Example: Lean Clay (CL)"
                R.string.example_desc_ch -> "Example: Fat Clay (CH)"
                else -> "Example: Silt (ML)"
            }

            _uiState.update {
                it.copy(
                    llSamples = example.llSamples,
                    plSamples = example.plSamples,
                    testInfo = it.testInfo.copy(sampleDescription = description),
                    calculationResult = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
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