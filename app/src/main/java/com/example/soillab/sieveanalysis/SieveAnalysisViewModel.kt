package com.example.soillab.sieveanalysis

import android.app.Application
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.sieveanalysis.report.*
import com.example.soillab.data.SoilLabDatabase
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

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf = _isGeneratingPdf.asStateFlow()

    private val _pdfFile = MutableStateFlow<File?>(null)
    val pdfFile = _pdfFile.asStateFlow()

    init {
        val reportId = savedStateHandle.get<String>("reportId")
        if (reportId != null) loadReport(reportId)
    }

    // --- إدارة المدخلات (تراكمي) ---
    fun updateSieveWeight(index: Int, weight: String) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.toMutableList()
            updatedSieves[index] = updatedSieves[index].copy(retainedWeight = weight)
            val calculatedSieves = calculatePassingRealTime(updatedSieves, state.parameters.initialWeight)
            state.copy(sieves = calculatedSieves)
        }
    }

    fun updateParameters(params: ClassificationParameters) {
        _uiState.update { state ->
            val calculatedSieves = calculatePassingRealTime(state.sieves, params.initialWeight)
            state.copy(parameters = params, sieves = calculatedSieves)
        }
    }

    private fun calculatePassingRealTime(sieves: List<Sieve>, totalWeightStr: String): List<Sieve> {
        val totalWeight = totalWeightStr.toDoubleOrNull() ?: return sieves
        if (totalWeight <= 0.0) return sieves

        return sieves.map { sieve ->
            val cumulativeRetained = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
            if (sieve.name.equals("Pan", true)) {
                sieve.copy(percentPassing = 0.0, cumulativeRetained = cumulativeRetained)
            } else {
                var passing = 0.0
                if (sieve.retainedWeight.isNotEmpty()) {
                    passing = ((totalWeight - cumulativeRetained) / totalWeight) * 100.0
                    if (passing < 0.0) passing = 0.0
                    if (passing > 100.0) passing = 100.0
                }
                if (sieve.retainedWeight.isNotEmpty()) {
                    sieve.copy(percentPassing = passing, cumulativeRetained = cumulativeRetained)
                } else {
                    sieve
                }
            }
        }
    }

    // --- الحساب الكامل ---
    fun calculate() {
        viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. استخدام القيم الحالية
                val sieves = _uiState.value.sieves
                val params = _uiState.value.parameters

                // 2. الحساب
                val result = SieveAnalysisCalculator.calculate(sieves, params)

                // 3. التصنيف
                val ll = params.liquidLimit.toDoubleOrNull() ?: 0.0
                val pl = params.plasticLimit.toDoubleOrNull() ?: 0.0
                val aashtoData = AashtoClassifier.classify(result.sieves, ll, pl)

                result.classification = SoilClassificationResult(
                    aashto = AASHTOResult(aashtoData.group, aashtoData.groupIndex, ""),
                    uscs = USCSResult("TBD", "")
                )

                _uiState.update {
                    it.copy(result = result, isLoading = false, sieves = result.sieves)
                }

                if ((result.materialLossPercentage ?: 0f) > 2.0f) {
                    _userMessage.emit(R.string.warning_high_material_loss)
                }

            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _userMessage.emit(R.string.error_calculation_failed)
            }
        }
    }

    // --- تحميل المثال ---
    fun loadExampleData() {
        val total = 2000.0
        val params = ClassificationParameters(total.toString(), "", "")

        val exampleSieves = Sieve.standardSet().map { sieve ->
            val cum = when (sieve.name) {
                "3\"" -> "0"; "2\"" -> "0"; "1.5\"" -> "0"; "1\"" -> "0"
                "3/4\"" -> "0"; "1/2\"" -> "0"
                "3/8\"" -> "200"; "No. 4" -> "600"; "No. 10" -> "1000"
                "No. 40" -> "1500"; "No. 60" -> "1600"; "No. 100" -> "1700"
                "No. 200" -> "1800"; "Pan" -> "2000"
                else -> ""
            }
            sieve.copy(retainedWeight = cum)
        }

        val calculated = calculatePassingRealTime(exampleSieves, params.initialWeight)

        _uiState.update {
            it.copy(
                sieves = calculated,
                parameters = params,
                testInfo = it.testInfo.copy(sampleDescription = "A-1-a Example (Cumulative)"),
                result = null,
                isLoading = false
            )
        }
        calculate()
    }

    // --- التصدير PDF ---
    fun exportReport() {
        val currentState = _uiState.value
        if (currentState.result == null) {
            viewModelScope.launch { calculate() }
            return
        }

        _isGeneratingPdf.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val profile = database.organizationProfileDao().getProfile() ?: OrganizationProfile()
                val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

                val ll = currentState.parameters.liquidLimit.toDoubleOrNull() ?: 0.0
                val pl = currentState.parameters.plasticLimit.toDoubleOrNull() ?: 0.0
                val aashtoData = AashtoClassifier.classify(currentState.sieves, ll, pl)

                val labels = SieveReportLabels(
                    application.getString(R.string.rep_sieve_size_mm),
                    application.getString(R.string.rep_percent_ret),
                    application.getString(R.string.rep_percent_pass),
                    application.getString(R.string.rep_axis_x),
                    application.getString(R.string.rep_axis_y),
                    application.getString(R.string.rep_classification_title),
                    application.getString(R.string.rep_remarks_title)
                )

                val projId = currentState.selectedBorehole?.projectId ?: "General"
                val projectInfo = mapOf(
                    application.getString(R.string.rep_project) to projId,
                    application.getString(R.string.rep_sample_no) to currentState.testInfo.sampleNo,
                    application.getString(R.string.rep_borehole) to currentState.testInfo.boreholeNo,
                    application.getString(R.string.rep_date_tested) to currentDate,
                    application.getString(R.string.rep_material_desc) to aashtoData.group
                )

                val rows = currentState.sieves.map { sieve ->
                    val limit = currentState.selectedSpec?.limits?.find { abs(it.sieveOpening - sieve.opening) < 0.001 }
                    val specText = if (limit != null) "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}" else ""
                    SieveReportData(
                        size = sieve.name, sizeVal = sieve.opening, ret = sieve.retainedWeight,
                        pass = String.format(Locale.US, "%.1f", sieve.percentPassing), spec = specText
                    )
                }

                val chartPoints = currentState.sieves.filter { it.opening > 0.0 }.map { Pair(it.opening, it.percentPassing) }
                val specLimits = currentState.selectedSpec?.limits?.map { SpecLimitPoint(it.sieveOpening, it.minPassing, it.maxPassing) }

                val classificationText = buildString {
                    append("${application.getString(R.string.aashto_label)}: ${aashtoData.group} (${aashtoData.groupIndex})\n")
                    if(aashtoData.materialDescRes != 0) append(application.getString(aashtoData.materialDescRes))
                }

                val payload = SieveReportPayload(
                    projectInfo, rows, chartPoints, classificationText,
                    currentState.testInfo.description, labels, specLimits
                )

                val engine = PdfReportEngine(application, profile)
                val file = engine.createCustomRendererReport("Sieve_${currentState.testInfo.sampleNo}", SieveReportRenderer(payload))
                _pdfFile.value = file

            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    // Helper Functions
    fun updateSpec(spec: Specification?) { _uiState.update { it.copy(selectedSpec = spec) } }
    fun showCustomSpecDialog(show: Boolean) { _uiState.update { it.copy(showingCustomSpecDialog = show) } }
    fun saveCustomSpec(name: String, limits: List<SpecificationLimit>) {
        val newSpec = Specification(UUID.randomUUID().toString(), name, 0, limits, true)
        _uiState.update { it.copy(customSpecs = it.customSpecs + newSpec, selectedSpec = newSpec, showingCustomSpecDialog = false )}
    }
    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(bh: Borehole) { _uiState.update { it.copy(selectedBorehole = bh, testInfo = it.testInfo.copy(boreholeNo = bh.name)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null) } }
    fun onTestInfoChange(info: TestInfo) { _uiState.update { it.copy(testInfo = info) } }
    fun onParamsChange(params: ClassificationParameters) = updateParameters(params)
    fun onSampleTypeChange(type: SampleType) {
        val newSieves = if (type == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet()
        _uiState.update { it.copy(sampleType = type, sieves = newSieves, result = null) }
    }
    private fun loadReport(id: String) {
        viewModelScope.launch {
            val report = sieveRepository.getReportById(id)
            if (report != null) {
                _uiState.update { it.copy(
                    currentReportId = report.id,
                    parameters = report.parameters,
                    testInfo = report.testInfo,
                    sieves = report.sieves,
                    result = report.result
                )}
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
        } catch (e: Exception) {}
    }
    fun saveReport() {
        val currentState = _uiState.value
        // السماح بالحفظ إذا كانت النتائج موجودة
        if (currentState.result == null) {
            calculate() // حاول الحساب
            return
        }
        viewModelScope.launch {
            sieveRepository.saveReport(SieveAnalysisReport(
                id = currentState.currentReportId ?: UUID.randomUUID().toString(),
                boreholeId = currentState.selectedBorehole?.id ?: "",
                parameters = currentState.parameters,
                testInfo = currentState.testInfo,
                sieves = currentState.result!!.sieves,
                result = currentState.result
            ))
            _userMessage.emit(R.string.report_saved_success)
        }
    }
}