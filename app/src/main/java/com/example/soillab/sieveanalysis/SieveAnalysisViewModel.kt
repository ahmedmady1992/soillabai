package com.example.soillab.sieveanalysis

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.repo.SieveRepository
// تأكد من أن مسارات الـ Report classes تتطابق مع ملفاتك، هنا افترضنا المسار بناءً على هيكل Clean Code

import com.example.soillab.sieveanalysis.report.SieveReportData
import com.example.soillab.sieveanalysis.report.SieveReportLabels
import com.example.soillab.sieveanalysis.report.SieveReportPayload
import com.example.soillab.sieveanalysis.report.SieveReportRenderer
import com.example.soillab.sieveanalysis.report.SpecLimitPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.log10

/**
 * حالة واجهة المستخدم (UI State) لاختبار التدرج.
 */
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
    private val application: Application,
    private val sieveRepository: SieveRepository,
    private val projectRepository: ProjectRepository,
    private val database: SoilLabDatabase,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    // إدارة الحالة باستخدام StateFlow
    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState = _uiState.asStateFlow()

    // الأحداث اللحظية (Toast, Navigation)
    private val _userMessage = MutableSharedFlow<Int>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    // حالة تصدير PDF
    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf = _isGeneratingPdf.asStateFlow()

    private val _pdfFile = MutableStateFlow<File?>(null)
    val pdfFile = _pdfFile.asStateFlow()

    init {
        // تحميل التقرير إذا تم تمرير ID عبر Navigation
        val reportId = savedStateHandle.get<String>("reportId")
        if (reportId != null) {
            loadReport(reportId)
        }
    }

    // ------------------------------------------------------------------------
    // ⚡ التعامل مع المدخلات (Input Handling)
    // ------------------------------------------------------------------------

    /**
     * تحديث وزن منخل معين.
     * يقوم بتحديث النسبة المئوية للمار لحظياً (Real-time Calculation) لتحسين تجربة المستخدم.
     */
    fun updateSieveWeight(index: Int, weight: String) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.toMutableList()
            updatedSieves[index] = updatedSieves[index].copy(retainedWeight = weight)

            // حساب "خفيف" للنسب المارة فقط لتحديث الواجهة فوراً
            val calculatedSieves = calculatePassingRealTime(updatedSieves, state.parameters.initialWeight)

            state.copy(sieves = calculatedSieves)
        }
    }

    /**
     * تحديث المعاملات (الوزن الكلي، LL، PL).
     */
    fun updateParameters(params: ClassificationParameters) {
        _uiState.update { state ->
            val calculatedSieves = calculatePassingRealTime(state.sieves, params.initialWeight)
            state.copy(parameters = params, sieves = calculatedSieves)
        }
    }

    /**
     * حساب بسيط للنسب المئوية لغرض العرض الفوري (بدون منطق هندسي معقد).
     */
    private fun calculatePassingRealTime(sieves: List<Sieve>, totalWeightStr: String): List<Sieve> {
        val totalWeight = totalWeightStr.toDoubleOrNull() ?: return sieves
        if (totalWeight <= 0.0) return sieves

        return sieves.map { sieve ->
            val cumulativeRetained = sieve.retainedWeight.toDoubleOrNull() ?: 0.0

            if (sieve.name.equals("Pan", true)) {
                sieve.copy(percentPassing = 0.0, cumulativeRetained = cumulativeRetained)
            } else {
                // المعادلة: المار = (الكلي - المحجوز التراكمي) / الكلي * 100
                var passing = 0.0
                if (sieve.retainedWeight.isNotEmpty()) {
                    passing = ((totalWeight - cumulativeRetained) / totalWeight) * 100.0
                    passing = passing.coerceIn(0.0, 100.0)
                }

                if (sieve.retainedWeight.isNotEmpty()) {
                    sieve.copy(percentPassing = passing, cumulativeRetained = cumulativeRetained)
                } else {
                    sieve
                }
            }
        }
    }

    // ------------------------------------------------------------------------
    // 🧠 الحسابات الهندسية (Core Logic)
    // ------------------------------------------------------------------------

    /**
     * تنفيذ الحسابات الكاملة (تدرج + تصنيف AASHTO + تصنيف USCS).
     * يتم استدعاء SieveAnalysisCalculator هنا.
     */
    fun calculate() {
        viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val currentState = _uiState.value
                val sieves = currentState.sieves
                val params = currentState.parameters

                // 🔥 استدعاء المحرك الهندسي المطور
                val result = SieveAnalysisCalculator.calculate(sieves, params)

                // تحديث الواجهة بالنتائج الكاملة
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            result = result,
                            isLoading = false,
                            sieves = result.sieves // تحديث القائمة بالقيم الدقيقة المحسوبة
                        )
                    }

                    // تنبيهات الجودة
                    if ((result.materialLossPercentage ?: 0f) > 2.0f) {
                        _userMessage.emit(R.string.warning_high_material_loss)
                    } else if (result.materialLossPercentage!! < 0f) {
                        _userMessage.emit(R.string.error_invalid_weights) // وزن المحجوز أكبر من الكلي
                    }
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_calculation_failed)
                    e.printStackTrace()
                }
            }
        }
    }

    // ------------------------------------------------------------------------
    // 📂 إدارة البيانات (Save/Load)
    // ------------------------------------------------------------------------

    fun saveReport() {
        val currentState = _uiState.value

        // إذا لم تكن النتائج موجودة، نحاول الحساب أولاً
        if (currentState.result == null) {
            calculate()
            // ننتظر قليلاً أو نراقب الـ State، لكن للتبسيط هنا سنعتمد على الحفظ في المحاولة التالية
            // أو يمكن نقل منطق الحفظ داخل الـ calculate في حالة الحفظ التلقائي
            viewModelScope.launch { _userMessage.emit(R.string.msg_calculating_please_save_again) }
            return
        }

        viewModelScope.launch {
            try {
                val report = SieveAnalysisReport(
                    id = currentState.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = currentState.selectedBorehole?.id ?: "",
                    parameters = currentState.parameters,
                    testInfo = currentState.testInfo,
                    sieves = currentState.result!!.sieves,
                    result = currentState.result
                )

                sieveRepository.saveReport(report)
                _uiState.update { it.copy(currentReportId = report.id) }
                _userMessage.emit(R.string.report_saved_success)

            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
            }
        }
    }

    private fun loadReport(id: String) {
        viewModelScope.launch {
            val report = sieveRepository.getReportById(id)
            if (report != null) {
                // جلب معلومات الجسة إذا وجدت
                val borehole = if (report.boreholeId.isNotEmpty()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                _uiState.update { it.copy(
                    currentReportId = report.id,
                    parameters = report.parameters,
                    testInfo = report.testInfo,
                    sieves = report.sieves,
                    result = report.result,
                    selectedBorehole = borehole
                )}
            }
        }
    }

    fun loadExampleData() {
        // بيانات مثال A-1-a قياسي
        val total = 2000.0
        val params = ClassificationParameters(total.toString(), "35", "10") // LL=35, PL=10

        val exampleSieves = Sieve.standardSet().map { sieve ->
            val cum = when (sieve.name) {
                "3\"", "2\"", "1.5\"", "1\"", "3/4\"", "1/2\"" -> "0"
                "3/8\"" -> "200"
                "No. 4" -> "600"
                "No. 10" -> "1000"
                "No. 40" -> "1500"
                "No. 60" -> "1600"
                "No. 100" -> "1700"
                "No. 200" -> "1800"
                "Pan" -> "2000"
                else -> ""
            }
            sieve.copy(retainedWeight = cum)
        }

        val calculatedForUi = calculatePassingRealTime(exampleSieves, params.initialWeight)

        _uiState.update {
            it.copy(
                sieves = calculatedForUi,
                parameters = params,
                testInfo = it.testInfo.copy(sampleDescription = "Auto-Generated Example (A-1-a / GW-GM)"),
                result = null,
                isLoading = false
            )
        }
        calculate() // تنفيذ الحساب الكامل
    }

    // ------------------------------------------------------------------------
    // 🖨️ التصدير (PDF Export)
    // ------------------------------------------------------------------------

    fun exportReport() {
        val currentState = _uiState.value
        if (currentState.result == null) {
            calculate()
            return
        }

        _isGeneratingPdf.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val profile = database.organizationProfileDao().getProfile() ?: OrganizationProfile()
                val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
                val result = currentState.result!!

                // تجهيز نصوص التصنيف
                val classificationText = buildString {
                    append("AASHTO: ${result.classification?.aashto?.groupName} (${result.classification?.aashto?.groupIndex})\n")
                    append("USCS: ${result.classification?.uscs?.groupSymbol} - ${result.classification?.uscs?.groupName}\n")

                    val dVals = "D10=${result.d10} | D30=${result.d30} | D60=${result.d60}"
                    val coeffs = "Cu=${result.cu} | Cc=${result.cc}"
                    append("$dVals\n$coeffs")
                }

                // تجهيز البيانات للجدول
                val rows = currentState.sieves.map { sieve ->
                    // البحث عن المواصفة المطابقة للمقاس
                    val limit = currentState.selectedSpec?.limits?.find { abs(it.sieveOpening - sieve.opening) < 0.001 }
                    val specText = if (limit != null) "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}" else ""

                    SieveReportData(
                        size = sieve.name,
                        sizeVal = sieve.opening,
                        ret = sieve.retainedWeight,
                        pass = String.format(Locale.US, "%.1f", sieve.percentPassing),
                        spec = specText
                    )
                }

                // تجهيز بيانات الرسم البياني
                val chartPoints = currentState.sieves
                    .filter { it.opening > 0.0 && it.percentPassing >= 0 }
                    .map { Pair(it.opening, it.percentPassing) }

                val specLimits = currentState.selectedSpec?.limits?.map {
                    SpecLimitPoint(it.sieveOpening, it.minPassing, it.maxPassing)
                }

                // نصوص التسميات (Labels)
                val labels = SieveReportLabels(
                    application.getString(R.string.rep_sieve_size_mm),
                    application.getString(R.string.rep_percent_ret),
                    application.getString(R.string.rep_percent_pass),
                    application.getString(R.string.rep_axis_x), // Grain Size (mm)
                    application.getString(R.string.rep_axis_y), // Percent Passing (%)
                    "Soil Classification",
                    application.getString(R.string.rep_remarks_title)
                )

                val projectInfo = mapOf(
                    application.getString(R.string.rep_project) to (currentState.selectedBorehole?.projectId ?: "N/A"),
                    application.getString(R.string.rep_sample_no) to currentState.testInfo.sampleNo,
                    application.getString(R.string.rep_borehole) to currentState.testInfo.boreholeNo,
                    application.getString(R.string.rep_date_tested) to currentDate,
                    "Tested By" to "Lab Technician"
                )

                val payload = SieveReportPayload(
                    projectInfo, rows, chartPoints, classificationText,
                    currentState.testInfo.description, labels, specLimits
                )

                // إنشاء ملف PDF
                val engine = PdfReportEngine(application, profile)
                val file = engine.createCustomRendererReport(
                    "Sieve_${currentState.testInfo.sampleNo}",
                    SieveReportRenderer(payload)
                )

                _pdfFile.value = file

            } catch (e: Exception) {
                e.printStackTrace()
                // يمكن إرسال رسالة خطأ هنا
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun openPdf(context: android.content.Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Log error
        }
    }

    // ------------------------------------------------------------------------
    // 🛠️ دوال مساعدة (Helpers)
    // ------------------------------------------------------------------------

    fun onSampleTypeChange(type: SampleType) {
        val newSieves = if (type == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet()
        _uiState.update { it.copy(sampleType = type, sieves = newSieves, result = null) }
    }

    fun updateSpec(spec: Specification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    fun showCustomSpecDialog(show: Boolean) {
        _uiState.update { it.copy(showingCustomSpecDialog = show) }
    }

    fun saveCustomSpec(name: String, limits: List<SpecificationLimit>) {
        val newSpec = Specification(UUID.randomUUID().toString(), name, 0, limits, true)
        _uiState.update {
            it.copy(
                customSpecs = it.customSpecs + newSpec,
                selectedSpec = newSpec,
                showingCustomSpecDialog = false
            )
        }
    }

    fun requestBoreholeLink() {
        viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) }
    }

    fun onBoreholeSelected(bh: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = bh,
                testInfo = it.testInfo.copy(boreholeNo = bh.name)
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update { it.copy(selectedBorehole = null) }
    }

    fun onTestInfoChange(info: TestInfo) {
        _uiState.update { it.copy(testInfo = info) }
    }

    fun onParamsChange(params: ClassificationParameters) = updateParameters(params)
}