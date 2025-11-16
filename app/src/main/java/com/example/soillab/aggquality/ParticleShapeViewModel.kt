package com.example.soillab.aggquality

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

// --- حالة الواجهة (UI State) لشاشة شكل الحبيبات ---
data class ParticleShapeUiState(
    val testInfo: TestInfo = TestInfo(), // معلومات العينة والمشروع
    val particleShapeData: ParticleShapeData = ParticleShapeData(), // بيانات إدخال الاختبار
    val particleShapeResult: ParticleShapeResult? = null, // نتائج الحسابات
    val isLoading: Boolean = false, // حالة التحميل
    val currentParticleShapeReportId: String? = null, // معرف التقرير الحالي (للتعديل)
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel لشاشة شكل الحبيبات ---
class ParticleShapeViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ParticleShapeUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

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

    // تحديث بيانات إدخال شكل الحبيبات
    fun onParticleShapeDataChange(newData: ParticleShapeData) = _uiState.update { it.copy(particleShapeData = newData) }

    // حساب نتائج شكل الحبيبات (النسبة المئوية التي تتجاوز النسبة)
    fun calculateParticleShape() {
        viewModelScope.launch {
            val result = SoilLogic.AggregateQualityCalculator.calculateParticleShape(_uiState.value.particleShapeData)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_particle_shape_weights)
                _uiState.update { it.copy(particleShapeResult = null) }
            } else {
                _uiState.update { it.copy(particleShapeResult = result) }
            }
        }
    }

    // تحميل بيانات مثال
    // 🟢 (تصحيح) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            val example: ExampleParticleShapeData = SoilLogic.ParticleShapeExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    // 🟢 (تصحيح) استخدام نص عام
                    testInfo = it.testInfo.copy(sampleDescription = "Example: ${example.data.particleType.name} (${example.data.ratio})"),
                    particleShapeData = example.data,
                    particleShapeResult = null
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
        if (state.particleShapeResult == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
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
                // حفظ التقرير في خيط منفصل (IO)
                val reportId = withContext(Dispatchers.IO) {
                    val report = ParticleShapeReport(
                        id = state.currentParticleShapeReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testInfo = state.testInfo,
                        data = state.particleShapeData,
                        result = state.particleShapeResult
                    )
                    repository.saveParticleShapeReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentParticleShapeReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("ParticleShapeViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = ParticleShapeUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loadedReport = repository.getParticleShapeReportById(reportId)
            if (loadedReport != null) {
                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (loadedReport.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(loadedReport.boreholeId)
                }

                _uiState.update {
                    it.copy(
                        testInfo = loadedReport.testInfo,
                        particleShapeData = loadedReport.data,
                        particleShapeResult = loadedReport.result,
                        currentParticleShapeReportId = loadedReport.id,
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
                    sampleNo = ""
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
}