package com.example.soillab.consolidation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.consolidation.repo.ConsolidationRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ConsolidationViewModel @Inject constructor(
    private val repository: ConsolidationRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _reportState = MutableStateFlow(ConsolidationTestReport())
    val reportState: StateFlow<ConsolidationTestReport> = _reportState.asStateFlow()

    private val reportIdArg: String? = savedStateHandle["reportId"]
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            // محاولة جلب اسم الجسّة لتعبئة الهيدر
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null

            _reportState.update {
                ConsolidationTestReport(
                    id = UUID.randomUUID().toString(),
                    boreholeId = boreholeId,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    )
                )
            }
        }
    }

    fun loadReport(id: String) {
        viewModelScope.launch {
            val report = repository.getReportById(id)
            if (report != null) {
                _reportState.value = report
            }
        }
    }

    // --- تحديث البيانات ---

    fun onTestInfoChanged(newTestInfo: TestInfo) {
        _reportState.update { it.copy(testInfo = newTestInfo) }
    }

    fun onDataChanged(newData: ConsolidationData) {
        _reportState.update { it.copy(data = newData) }
    }

    fun onReadingChanged(index: Int, reading: ConsolidationReading) {
        _reportState.update { currentState ->
            val currentData = currentState.data
            val updatedReadings = currentData.readings.toMutableList()
            if (index >= 0 && index < updatedReadings.size) {
                updatedReadings[index] = reading
            }
            currentState.copy(data = currentData.copy(readings = updatedReadings))
        }
    }

    fun addReading() {
        _reportState.update { currentState ->
            val currentData = currentState.data
            val newReading = ConsolidationReading(pressure = "")
            val updatedReadings = currentData.readings + newReading
            currentState.copy(data = currentData.copy(readings = updatedReadings))
        }
    }

    fun removeReading(index: Int) {
        _reportState.update { currentState ->
            val currentData = currentState.data
            if (currentData.readings.size > 1) {
                val updatedReadings = currentData.readings.toMutableList()
                updatedReadings.removeAt(index)
                currentState.copy(data = currentData.copy(readings = updatedReadings))
            } else {
                currentState
            }
        }
    }

    // --- الحساب والحفظ ---

    fun calculate() {
        // استدعاء دالة الحساب (يجب أن تكون top-level function في ConsolidationLogic.kt)
        val result = calculateConsolidation(_reportState.value.data)
        _reportState.update { it.copy(result = result) }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            calculate() // التأكد من تحديث النتائج قبل الحفظ
            val currentState = _reportState.value

            // 1. حفظ التقرير التفصيلي
            repository.saveReport(currentState)

            // 2. حفظ الملخص [New]
            if (currentState.result != null) {
                val summaryText = "Cc: ${String.format(Locale.US, "%.3f", currentState.result!!.compressionIndex)}, Cr: ${String.format(Locale.US, "%.3f", currentState.result!!.recompressionIndex)}"
                val summary = ReportSummary(
                    reportId = currentState.id,
                    boreholeId = currentState.boreholeId,
                    testType = AppScreen.CONSOLIDATION_TEST,
                    sampleNo = currentState.testInfo.sampleNo,
                    testDate = currentState.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)
            }
        }
    }
}