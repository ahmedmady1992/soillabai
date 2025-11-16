package com.example.soillab.directshear

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.DirectShearData
import com.example.soillab.data.DirectShearReport
import com.example.soillab.data.DirectShearSpecimenPoint
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.SoilLogic // 🟢 (إضافة) استيراد SoilLogic
import com.example.soillab.data.TestInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class DirectShearViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IReportRepository
) : ViewModel() {

    private val _reportState = MutableStateFlow(DirectShearReport())
    val reportState: StateFlow<DirectShearReport> = _reportState.asStateFlow()

    private val reportId: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    init {
        viewModelScope.launch {
            if (reportId == null || reportId == "new") {
                // إنشاء تقرير جديد مرتبط بالجسّة
                _reportState.value = DirectShearReport(
                    id = UUID.randomUUID().toString(),
                    boreholeId = boreholeId
                )
            } else {
                // 🟢 (تصحيح) جلب تقرير موجود باستخدام الدالة الصحيحة (ById)
                val report = repository.getDirectShearReportById(reportId)
                if (report != null) {
                    _reportState.value = report
                }
            }
        }
    }

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _reportState.value = _reportState.value.copy(testInfo = newTestInfo)
    }

    fun onDataChanged(newData: DirectShearData) {
        _reportState.value = _reportState.value.copy(data = newData)
    }

    fun onSpecimenChanged(index: Int, specimen: DirectShearSpecimenPoint) {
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
        val newSpecimen = DirectShearSpecimenPoint(id = (currentData.specimens.maxOfOrNull { it.id } ?: 0) + 1)
        val updatedSpecimens = currentData.specimens + newSpecimen
        _reportState.value = _reportState.value.copy(
            data = currentData.copy(specimens = updatedSpecimens)
        )
    }

    fun removeSpecimen(specimen: DirectShearSpecimenPoint) {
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
        val result = SoilLogic.calculateDirectShear(_reportState.value.data)
        _reportState.value = _reportState.value.copy(result = result)
    }

    fun saveReport() {
        viewModelScope.launch {
            // تنفيذ الحساب قبل الحفظ للتأكد من أن النتائج محدثة
            calculate()
            repository.saveDirectShearReport(_reportState.value)
        }
    }
}