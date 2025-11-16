package com.example.soillab.unconfined

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.SoilLogic // 🟢 (إضافة) استيراد SoilLogic
import com.example.soillab.data.TestInfo
import com.example.soillab.data.UnconfinedTestData
import com.example.soillab.data.UnconfinedTestReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class UnconfinedViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IReportRepository
) : ViewModel() {

    private val _reportState = MutableStateFlow(UnconfinedTestReport())
    val reportState: StateFlow<UnconfinedTestReport> = _reportState.asStateFlow()

    private val reportId: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    init {
        viewModelScope.launch {
            if (reportId == null || reportId == "new") {
                // إنشاء تقرير جديد
                _reportState.value = UnconfinedTestReport(
                    id = UUID.randomUUID().toString(),
                    boreholeId = boreholeId
                )
            } else {
                // 🟢 (تصحيح) جلب تقرير موجود باستخدام الدالة الصحيحة (ById)
                val report = repository.getUnconfinedTestReportById(reportId)
                if (report != null) {
                    _reportState.value = report
                }
            }
        }
    }

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _reportState.value = _reportState.value.copy(testInfo = newTestInfo)
    }

    fun onDataChanged(newData: UnconfinedTestData) {
        _reportState.value = _reportState.value.copy(data = newData)
    }

    fun calculate() {
        // 🟢 (تصحيح) استدعاء الدالة من SoilLogic
        val result = SoilLogic.calculateUnconfinedTest(_reportState.value.data)
        _reportState.value = _reportState.value.copy(result = result)
    }

    fun saveReport() {
        viewModelScope.launch {
            calculate() // التأكد من الحساب قبل الحفظ
            repository.saveUnconfinedTestReport(_reportState.value)
        }
    }
}