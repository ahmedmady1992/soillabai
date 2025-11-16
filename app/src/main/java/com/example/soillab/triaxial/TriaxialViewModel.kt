package com.example.soillab.triaxial

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.SoilLogic // 🟢 (إضافة) استيراد SoilLogic
import com.example.soillab.data.TestInfo
import com.example.soillab.data.TriaxialTestData
import com.example.soillab.data.TriaxialTestReport
import com.example.soillab.data.TriaxialSpecimenPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class TriaxialViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IReportRepository
) : ViewModel() {

    private val _reportState = MutableStateFlow(TriaxialTestReport())
    val reportState: StateFlow<TriaxialTestReport> = _reportState.asStateFlow()

    private val reportId: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    init {
        viewModelScope.launch {
            if (reportId == null || reportId == "new") {
                // إنشاء تقرير جديد
                _reportState.value = TriaxialTestReport(
                    id = UUID.randomUUID().toString(),
                    boreholeId = boreholeId
                )
            } else {
                // 🟢 (تصحيح) جلب تقرير موجود باستخدام الدالة الصحيحة (ById)
                val report = repository.getTriaxialTestReportById(reportId)
                if (report != null) {
                    _reportState.value = report
                }
            }
        }
    }

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _reportState.value = _reportState.value.copy(testInfo = newTestInfo)
    }

    fun onDataChanged(newData: TriaxialTestData) {
        _reportState.value = _reportState.value.copy(data = newData)
    }

    fun onSpecimenChanged(index: Int, specimen: TriaxialSpecimenPoint) {
        val currentData = _reportState.value.data
        val updatedSpecimens = currentData.specimens.toMutableList()
        if (index >= 0 && index < updatedSpecimens.size) {
            updatedSpecimens[index] = specimen
        }
        _reportState.value = _reportState.value.copy(
            data = currentData.copy(specimens = updatedSpecimens)
        )
    }

    fun addSpecimen() {
        val currentData = _reportState.value.data
        val newSpecimen = TriaxialSpecimenPoint(id = (currentData.specimens.maxOfOrNull { it.id } ?: 0) + 1)
        val updatedSpecimens = currentData.specimens + newSpecimen
        _reportState.value = _reportState.value.copy(
            data = currentData.copy(specimens = updatedSpecimens)
        )
    }

    fun removeSpecimen(specimen: TriaxialSpecimenPoint) {
        val currentData = _reportState.value.data
        if (currentData.specimens.size > 1) { // يجب أن تبقى عينة واحدة على الأقل
            val updatedSpecimens = currentData.specimens.filter { it.id != specimen.id }
            _reportState.value = _reportState.value.copy(
                data = currentData.copy(specimens = updatedSpecimens)
            )
        }
    }

    fun calculate() {
        // 🟢 (تصحيح) استدعاء الدالة من SoilLogic
        val result = SoilLogic.calculateTriaxialTest(_reportState.value.data)
        _reportState.value = _reportState.value.copy(result = result)
    }

    fun saveReport() {
        viewModelScope.launch {
            calculate() // التأكد من الحساب قبل الحفظ
            repository.saveTriaxialTestReport(_reportState.value)
        }
    }
}