package com.example.soillab.consolidation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.ConsolidationData
import com.example.soillab.data.ConsolidationReading
import com.example.soillab.data.ConsolidationTestReport
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.SoilLogic // 🟢 (إضافة) استيراد SoilLogic
import com.example.soillab.data.TestInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class ConsolidationViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IReportRepository
) : ViewModel() {

    private val _reportState = MutableStateFlow(ConsolidationTestReport())
    val reportState: StateFlow<ConsolidationTestReport> = _reportState.asStateFlow()

    private val reportId: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    init {
        viewModelScope.launch {
            if (reportId == null || reportId == "new") {
                // إنشاء تقرير جديد
                _reportState.value = ConsolidationTestReport(
                    id = UUID.randomUUID().toString(),
                    boreholeId = boreholeId
                )
            } else {
                // 🟢 (تصحيح) جلب تقرير موجود باستخدام الدالة الصحيحة (ById)
                val report = repository.getConsolidationTestReportById(reportId)
                if (report != null) {
                    _reportState.value = report
                }
            }
        }
    }

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _reportState.value = _reportState.value.copy(testInfo = newTestInfo)
    }

    fun onDataChanged(newData: ConsolidationData) {
        _reportState.value = _reportState.value.copy(data = newData)
    }

    fun onReadingChanged(index: Int, reading: ConsolidationReading) {
        val currentData = _reportState.value.data
        val updatedReadings = currentData.readings.toMutableList()
        if (index >= 0 && index < updatedReadings.size) {
            updatedReadings[index] = reading
        }
        _reportState.value = _reportState.value.copy(
            data = currentData.copy(readings = updatedReadings)
        )
    }

    fun addReading() {
        val currentData = _reportState.value.data
        val newReading = ConsolidationReading(pressure = "")
        val updatedReadings = currentData.readings + newReading
        _reportState.value = _reportState.value.copy(
            data = currentData.copy(readings = updatedReadings)
        )
    }

    fun removeReading(index: Int) {
        val currentData = _reportState.value.data
        if (currentData.readings.size > 1) {
            val updatedReadings = currentData.readings.toMutableList()
            updatedReadings.removeAt(index)
            _reportState.value = _reportState.value.copy(
                data = currentData.copy(readings = updatedReadings)
            )
        }
    }

    fun calculate() {
        // 🟢 (تصحيح) استدعاء الدالة من SoilLogic
        val result = SoilLogic.calculateConsolidation(_reportState.value.data)
        _reportState.value = _reportState.value.copy(result = result)
    }

    fun saveReport() {
        viewModelScope.launch {
            calculate() // التأكد من الحساب قبل الحفظ
            repository.saveConsolidationTestReport(_reportState.value)
        }
    }
}