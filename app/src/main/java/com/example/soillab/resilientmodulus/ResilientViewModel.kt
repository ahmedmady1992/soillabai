package com.example.soillab.resilientmodulus

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole // 🟢 (إضافة)
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.ModulusTestPoint // (من DataModels)
import com.example.soillab.data.ResilientModulusCalculator // (من SoilLogic)
import com.example.soillab.data.ResilientModulusReport // (من DataModels)
import com.example.soillab.data.ResilientModulusResult // (من DataModels)
import com.example.soillab.data.TestInfo
// 🟢 (تصحيح 9, 10) استيراد النوع الصحيح من DataModels
import com.example.soillab.data.ModulusTestType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import kotlin.math.PI
import kotlin.math.pow


// ❌ (تصحيح 9, 10) تم حذف تعريف enum المكرر من هنا

// حالة واجهة معامل المرونة
data class ResilientModulusUiState(
    val testInfo: TestInfo = TestInfo(),
    val sampleHeight: String = "", // (mm)
    val sampleDiameter: String = "", // (mm)
    val testType: ModulusTestType = ModulusTestType.SUBGRADE,
    // 🟢 (تصحيح 2) استدعاء الدالة المساعدة الجديدة
    val sequences: List<ModulusTestPoint> = ResilientViewModel.getStandardSequences(ModulusTestType.SUBGRADE),
    val result: ResilientModulusResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// 🟢 (تصحيح 1) تغيير اسم الكلاس ليتطابق مع اسم الملف
class ResilientViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ResilientModulusUiState())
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
            _uiState.value = ResilientModulusUiState() // إعادة تعيين
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getResilientModulusReportById(reportId)

            if (report != null) {
                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        sampleHeight = report.sampleHeight.toString(),
                        sampleDiameter = report.sampleDiameter.toString(),
                        // 🟢 (تصحيح 10) النوع الآن متطابق
                        testType = report.testType,
                        sequences = report.sequences,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole, // 🟢 تحديث الحالة
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
     */
    fun saveReport() {
        val state = _uiState.value
        // 🟢 (تعديل) التحقق من الربط أو الإدخال اليدوي
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                // 🟢 (جديد) إذا لم يتم إدخال بيانات يدوية ولم يتم الربط، اطلب الربط
                if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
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
                    val report = ResilientModulusReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testInfo = state.testInfo,
                        sampleHeight = state.sampleHeight.toDoubleOrNull() ?: 0.0,
                        sampleDiameter = state.sampleDiameter.toDoubleOrNull() ?: 0.0,
                        // 🟢 (تصحيح 9) النوع الآن متطابق
                        testType = state.testType,
                        sequences = state.sequences,
                        result = state.result
                    )
                    repository.saveResilientModulusReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("MrViewModel", "Error saving report", e)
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
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.name,
                    sampleNo = "" // يمكن تركه فارغاً أو إضافة منطق لاحقاً
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(
                    boreholeNo = "",
                    sampleNo = ""
                )
            )
        }
    }

    // 🟢 (تعديل) تحديث معلومات العينة
    fun onTestInfoChange(newInfo: TestInfo) {
        // لا تسمح بالتعديل اليدوي لحقول الجسّة إذا كانت مرتبطة
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update {
                it.copy(
                    testInfo = newInfo.copy(
                        boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo
                    )
                )
            }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onSampleHeightChange(height: String) {
        _uiState.update { it.copy(sampleHeight = height) }
    }
    fun onSampleDiameterChange(diameter: String) {
        _uiState.update { it.copy(sampleDiameter = diameter) }
    }

    // عند تغيير نوع الاختبار (تربة أو ركام)، يتم تحديث قائمة التسلسلات
    fun onTestTypeChange(testType: ModulusTestType) {
        _uiState.update {
            it.copy(
                testType = testType,
                // 🟢 (تصحيح 3) استدعاء الدالة المساعدة الجديدة
                sequences = getStandardSequences(testType), // تحميل التسلسلات القياسية الجديدة
                result = null // مسح النتائج القديمة
            )
        }
    }

    // تحديث قيمة "التشوه المرن" الذي أدخله المستخدم لتسلسل معين
    fun onDeformationChange(index: Int, deformation: String) {
        _uiState.update { state ->
            val newSequences = state.sequences.mapIndexed { i, sequence ->
                if (i == index) {
                    sequence.copy(resilientDeformation_mm = deformation)
                } else {
                    sequence
                }
            }
            state.copy(sequences = newSequences, result = null) // مسح النتيجة عند أي تعديل
        }
    }

    fun calculate() {
        viewModelScope.launch {
            val state = _uiState.value
            val height = state.sampleHeight.toDoubleOrNull()
            val diameter = state.sampleDiameter.toDoubleOrNull()

            // 🟢 (تصحيح 4) استخدام نص خطأ موجود
            if (height == null || height <= 0 || diameter == null || diameter <= 0) {
                _userMessage.emit(R.string.error_invalid_sample_height)
                return@launch
            }

            // التأكد من إدخال جميع قيم التشوه
            if (state.sequences.any { it.resilientDeformation_mm.isBlank() }) {
                // 🟢 (تصحيح 5) استخدام نص خطأ موجود
                _userMessage.emit(R.string.error_fill_all_deformations)
                return@launch
            }

            _uiState.update { it.copy(isLoading = true) }
            // إجراء الحسابات المعقدة (الانحدار الخطي اللوغاريتمي) في خيط منفصل
            val result = withContext(Dispatchers.Default) {
                // 🟢 (تصحيح 6, 7) تمرير المعاملات بالأسماء الصحيحة
                ResilientModulusCalculator.calculate(
                    sequences = state.sequences,
                    sampleHeightMm = height,
                    sampleDiameterMm = diameter
                )
            }
            _uiState.update { it.copy(isLoading = false) }

            if (result == null) {
                _userMessage.emit(R.string.error_regression_failed) // خطأ في الانحدار
                _uiState.update { it.copy(result = null) }
            } else {
                _uiState.update { it.copy(result = result) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Subgrade Soil (AASHTO T-307)"),
                    sampleHeight = "152.4", // 6 inches
                    sampleDiameter = "71.1", // 2.8 inches
                    // 🟢 (تصحيح 8) استدعاء الدالة المساعدة الجديدة
                    sequences = getExampleSubgradeData()
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    // 🟢 (تصحيح 1, 2, 3, 8) إضافة الدوال المساعدة المفقودة
    companion object {
        /**
         * جلب التسلسلات القياسية (AASHTO T-307) بناءً على نوع الاختبار.
         */
        fun getStandardSequences(type: ModulusTestType): List<ModulusTestPoint> {
            return if (type == ModulusTestType.SUBGRADE) {
                // تسلسلات اختبار التربة (15 تسلسل)
                listOf(
                    ModulusTestPoint(1, 20.7, 13.8),
                    ModulusTestPoint(2, 20.7, 27.6),
                    ModulusTestPoint(3, 20.7, 41.4),
                    ModulusTestPoint(4, 20.7, 55.2),
                    ModulusTestPoint(5, 20.7, 68.9),
                    ModulusTestPoint(6, 13.8, 13.8),
                    ModulusTestPoint(7, 13.8, 27.6),
                    ModulusTestPoint(8, 13.8, 41.4),
                    ModulusTestPoint(9, 13.8, 55.2),
                    ModulusTestPoint(10, 13.8, 68.9),
                    ModulusTestPoint(11, 6.9, 13.8),
                    ModulusTestPoint(12, 6.9, 27.6),
                    ModulusTestPoint(13, 6.9, 41.4),
                    ModulusTestPoint(14, 6.9, 55.2),
                    ModulusTestPoint(15, 6.9, 68.9)
                )
            } else {
                // تسلسلات اختبار الركام (15 تسلسل، إجهادات أعلى)
                listOf(
                    ModulusTestPoint(1, 34.5, 34.5),
                    ModulusTestPoint(2, 34.5, 68.9),
                    ModulusTestPoint(3, 34.5, 103.4),
                    ModulusTestPoint(4, 34.5, 137.9),
                    ModulusTestPoint(5, 34.5, 206.8),
                    ModulusTestPoint(6, 68.9, 68.9),
                    ModulusTestPoint(7, 68.9, 137.9),
                    ModulusTestPoint(8, 68.9, 206.8),
                    ModulusTestPoint(9, 68.9, 275.8),
                    ModulusTestPoint(10, 68.9, 413.7),
                    ModulusTestPoint(11, 103.4, 103.4),
                    ModulusTestPoint(12, 103.4, 206.8),
                    ModulusTestPoint(13, 103.4, 310.3),
                    ModulusTestPoint(14, 103.4, 413.7),
                    ModulusTestPoint(15, 103.4, 620.5)
                )
            }
        }

        /**
         * جلب بيانات مثال للتربة (Subgrade).
         */
        fun getExampleSubgradeData(): List<ModulusTestPoint> {
            val baseSequences = getStandardSequences(ModulusTestType.SUBGRADE)
            // إضافة قيم تشوه (Deformation) واقعية (كمثال)
            return baseSequences.map {
                val deformation = when(it.sequenceNo) {
                    1 -> "0.152"
                    2 -> "0.290"
                    3 -> "0.421"
                    4 -> "0.548"
                    5 -> "0.671"
                    6 -> "0.165"
                    7 -> "0.315"
                    8 -> "0.458"
                    9 -> "0.597"
                    10 -> "0.731"
                    11 -> "0.183"
                    12 -> "0.350"
                    13 -> "0.511"
                    14 -> "0.667"
                    15 -> "0.819"
                    else -> "0.0"
                }
                it.copy(resilientDeformation_mm = deformation)
            }
        }
    }
}