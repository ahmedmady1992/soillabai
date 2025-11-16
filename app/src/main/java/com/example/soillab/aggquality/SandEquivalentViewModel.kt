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

data class SandEquivalentUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: SandEquivalentData = SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1))),
    val result: SandEquivalentResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

class SandEquivalentViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SandEquivalentUiState())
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

    fun onDataChange(newData: SandEquivalentData) = _uiState.update { it.copy(data = newData) }

    fun addReading() {
        _uiState.update { state ->
            val newId = (state.data.readings.maxOfOrNull { it.id } ?: 0) + 1
            val newReadings = state.data.readings + SandEquivalentReading(id = newId)
            state.copy(data = state.data.copy(readings = newReadings))
        }
    }

    fun removeReading(id: Int) {
        _uiState.update { state ->
            val newReadings = state.data.readings.filter { it.id != id }
            state.copy(data = state.data.copy(readings = newReadings))
        }
    }

    fun onReadingChange(id: Int, clay: String, sand: String) {
        _uiState.update { state ->
            val newReadings = state.data.readings.map {
                if (it.id == id) {
                    it.copy(clayReading = clay, sandReading = sand)
                } else {
                    it
                }
            }
            state.copy(data = state.data.copy(readings = newReadings))
        }
    }

    fun calculate() {
        viewModelScope.launch {
            val result = SoilLogic.AggregateQualityCalculator.calculateSandEquivalent(_uiState.value.data)
            if (result == null) {
                _userMessage.emit(R.string.error_invalid_numbers)
                _uiState.update { it.copy(result = null) }
            } else {
                _uiState.update { it.copy(result = result) }
            }
        }
    }

    // 🟢 (تصحيح) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            // 🟢 (تصحيح) قمنا بالوصول إلى خاصية .data
            val exampleData = SoilLogic.SandEquivalentExampleDataGenerator.generate().data
            _uiState.update {
                it.copy(
                    // 🟢 (تصحيح) استخدام نص عام
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Sand Equivalent Test"),
                    data = exampleData, // 🟢 (تصحيح)
                    result = null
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
                    val report = SandEquivalentReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        testInfo = state.testInfo,
                        data = state.data,
                        result = state.result
                    )
                    repository.saveSandEquivalentReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SandEqViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = SandEquivalentUiState(data = SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1))))
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getSandEquivalentReportById(reportId)
            if (report != null) {
                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data ?: SandEquivalentData(readings = listOf(SandEquivalentReading(id = 1))),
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