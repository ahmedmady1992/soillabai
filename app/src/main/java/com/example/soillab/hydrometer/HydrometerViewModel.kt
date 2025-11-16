package com.example.soillab.hydrometer

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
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

// حالة واجهة المستخدم لاختبار الهيدروميتر (محدثة)
data class HydrometerUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: HydrometerData = HydrometerData(),
    val result: HydrometerResult? = null,
    val isCalculated: Boolean = false, // <-- 🟢 تم إضافة هذا السطر
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

// ViewModel (مصحح بالكامل)
class HydrometerViewModel(
    private val repository: IReportRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(HydrometerUiState())
    val uiState: StateFlow<HydrometerUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    // استخراج المعرفات من SavedStateHandle
    private val boreholeId: String? = savedStateHandle["boreholeId"]
    private val reportId: String? = savedStateHandle["reportId"]

    init {
        loadReportForEditing(reportId)
    }

    // --- تحميل وحفظ التقرير ---

    fun loadReportForEditing(reportIdToLoad: String?) {
        if (reportIdToLoad == null || reportIdToLoad == "new") {
            // إنشاء تقرير جديد، والتحقق مما إذا كان مرتبطاً بـ boreholeId
            viewModelScope.launch {
                var initialTestInfo = TestInfo()
                var linkedBorehole: Borehole? = null
                if (boreholeId != null && boreholeId != "NEW_FROM_DASHBOARD" && boreholeId != "FROM_HUB" && boreholeId != "FROM_SEARCH") {
                    linkedBorehole = repository.getBoreholeById(boreholeId)
                    if (linkedBorehole != null) {
                        initialTestInfo = initialTestInfo.copy(boreholeNo = linkedBorehole.name)
                    }
                }
                _uiState.update {
                    it.copy(
                        testInfo = initialTestInfo,
                        selectedBorehole = linkedBorehole,
                        currentReportId = null // ضمان أنه تقرير جديد
                    )
                }
            }
            return
        }

        // تحميل تقرير موجود
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getHydrometerReportById(reportIdToLoad)
            if (report != null) {
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false,
                        isCalculated = report.result != null // 🟢 تحديث الحالة عند التحميل
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                    _onRequestBoreholeLink.emit(Unit)
                }
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = HydrometerReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId,
                        testInfo = state.testInfo,
                        data = state.data,
                        result = state.result
                    )
                    repository.saveHydrometerReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("HydrometerVM", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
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

    // --- تحديث مدخلات المستخدم ---

    fun onTestInfoChange(newInfo: TestInfo) {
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
        val result = SoilLogic.HydrometerCalculator.calculate(state.data)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            _uiState.update { it.copy(result = null, isCalculated = false) }
        } else {
            _uiState.update { it.copy(result = result, isCalculated = true) }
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
}