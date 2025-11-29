package com.example.soillab.sieveanalysis

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.engine.renderers.SieveReportData
import com.example.soillab.reports.engine.renderers.SieveReportLabels
import com.example.soillab.reports.engine.renderers.SieveReportPayload
import com.example.soillab.reports.engine.renderers.SieveReportRenderer
import com.example.soillab.reports.engine.renderers.SpecLimitPoint
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.sieveanalysis.repo.SieveRepository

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
    val parameters: ClassificationParameters = ClassificationParameters(weighingMethod = WeighingMethod.CUMULATIVE),
    val sieves: List<Sieve> = Sieve.standardSet(),
    val sampleType: SampleType = SampleType.SOIL,
    val result: SieveAnalysisResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedSpec: SieveSpecification? = null,
    val customSpecs: List<SieveSpecification> = emptyList(),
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
        if (reportId != null) {
            loadReport(reportId)
        }
    }

    fun toggleWeighingMethod(isCumulative: Boolean) {
        val newMethod = if(isCumulative) WeighingMethod.CUMULATIVE else WeighingMethod.INDIVIDUAL
        val params = _uiState.value.parameters.copy(weighingMethod = newMethod)
        updateParameters(params)
    }

    fun updateSieveWeights(index: Int, weightStr: String) {
        _uiState.update { state ->
            val updatedSieves = state.sieves.toMutableList()
            updatedSieves[index] = updatedSieves[index].copy(retainedWeight = weightStr)
            val calculatedSieves = calculatePassingRealTime(updatedSieves, state.parameters)
            state.copy(sieves = calculatedSieves)
        }
    }

    fun updateParameters(params: ClassificationParameters) {
        _uiState.update { state ->
            val calculatedSieves = calculatePassingRealTime(state.sieves, params)
            state.copy(parameters = params, sieves = calculatedSieves)
        }
    }

    private fun calculatePassingRealTime(sieves: List<Sieve>, params: ClassificationParameters): List<Sieve> {
        val totalWeight = params.initialWeight.toDoubleOrNull() ?: return sieves
        if (totalWeight <= 0.0) return sieves

        var runningSum = 0.0
        return sieves.map { sieve ->
            val inputVal = sieve.retainedWeight.toDoubleOrNull() ?: 0.0
            val cumulative = if (params.weighingMethod == WeighingMethod.CUMULATIVE) {
                inputVal
            } else {
                if (!sieve.name.equals("Pan", true)) {
                    runningSum += inputVal
                    runningSum
                } else 0.0
            }

            if (!sieve.name.equals("Pan", true)) {
                var passing = ((totalWeight - cumulative) / totalWeight) * 100.0
                passing = passing.coerceIn(0.0, 100.0)
                sieve.copy(percentPassing = passing, cumulativeRetained = cumulative)
            } else {
                sieve
            }
        }
    }

    fun calculate() {
        viewModelScope.launch(Dispatchers.Default) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val currentState = _uiState.value
                val result = SieveAnalysisCalculator.calculate(currentState.sieves, currentState.parameters)
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(result = result, isLoading = false, sieves = result.sieves) }
                    if (result.validationWarnings.isNotEmpty()) {
                        _userMessage.emit(R.string.warning_high_material_loss)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(R.string.error_calculation_failed)
                    e.printStackTrace()
                }
            }
        }
    }

    fun saveReport() {
        val currentState = _uiState.value
        if (currentState.result == null) {
            calculate()
            return
        }
        viewModelScope.launch {
            try {
                val report = SieveAnalysisReport(
                    id = currentState.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = currentState.selectedBorehole?.id ?: "",
                    parameters = currentState.parameters,
                    testInfo = currentState.testInfo,
                    sieves = currentState.result!!.sieves,
                    result = currentState.result
                )
                sieveRepository.saveReport(report)
                _uiState.update { it.copy(currentReportId = report.id) }
                _userMessage.emit(R.string.report_saved_success)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
            }
        }
    }

    private fun loadReport(id: String) {
        viewModelScope.launch {
            val report = sieveRepository.getReportById(id)
            if (report != null) {
                val borehole = if (report.boreholeId.isNotEmpty()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null
                _uiState.update { it.copy(
                    currentReportId = report.id,
                    parameters = report.parameters,
                    testInfo = report.testInfo,
                    sieves = report.sieves,
                    result = report.result,
                    selectedBorehole = borehole
                )}
            }
        }
    }

    fun loadExampleData() {
        val total = 2000.0
        val params = ClassificationParameters(
            initialWeight = total.toString(),
            weighingMethod = WeighingMethod.CUMULATIVE,
            liquidLimit = "35",
            plasticLimit = "10"
        )
        val exampleSieves = Sieve.standardSet().map { sieve ->
            val cumVal = when (sieve.name) {
                "3/8\"" -> 200.0
                "No. 4" -> 600.0
                "No. 10" -> 1000.0
                "No. 40" -> 1500.0
                "No. 60" -> 1600.0
                "No. 100" -> 1700.0
                "No. 200" -> 1800.0
                "Pan" -> 2000.0
                else -> 0.0
            }
            val displayVal = if(cumVal > 0) String.format(Locale.US, "%.0f", cumVal) else ""
            sieve.copy(retainedWeight = displayVal)
        }
        _uiState.update { it.copy(sieves = exampleSieves, parameters = params, testInfo = it.testInfo.copy(sampleDescription = "Example Data"), result = null, isLoading = false) }
        calculate()
    }

    fun exportReport() {
        val currentState = _uiState.value
        if (currentState.result == null) { calculate(); return }
        _isGeneratingPdf.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val profile = database.organizationProfileDao().getProfile() ?: OrganizationProfile()
                val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())
                val result = currentState.result!!
                val classificationText = buildString {
                    append("AASHTO: ${result.classification?.aashto?.groupName} (${result.classification?.aashto?.groupIndex})\n")
                    append("USCS: ${result.classification?.uscs?.groupSymbol} - ${result.classification?.uscs?.groupName}\n")
                    append("D10=${result.d10} | D30=${result.d30} | D60=${result.d60}\nCu=${result.cu} | Cc=${result.cc}")
                }
                val rows = currentState.sieves.map { sieve ->
                    val limit = currentState.selectedSpec?.limits?.find { abs(it.sieveOpening - sieve.opening) < 0.001 }
                    val specText = if (limit != null) "${limit.minPassing.toInt()}-${limit.maxPassing.toInt()}" else ""
                    val retDisplay = if(sieve.cumulativeRetained > 0) String.format(Locale.US, "%.1f", sieve.cumulativeRetained) else "-"
                    SieveReportData(
                        sieve.name,
                        sieve.opening,
                        retDisplay,
                        String.format(Locale.US, "%.1f", sieve.percentPassing),
                        specText
                    )
                }
                val chartPoints = currentState.sieves.filter { it.opening > 0.0 && it.percentPassing >= 0 }.map { Pair(it.opening, it.percentPassing) }
                val specLimits = currentState.selectedSpec?.limits?.map {
                    SpecLimitPoint(
                        it.sieveOpening,
                        it.minPassing,
                        it.maxPassing
                    )
                }
                val labels = SieveReportLabels(
                    application.getString(R.string.rep_sieve_size_mm),
                    "Cum. Ret.",
                    application.getString(R.string.rep_percent_pass),
                    application.getString(R.string.rep_axis_x),
                    application.getString(R.string.rep_axis_y),
                    "Classification",
                    application.getString(R.string.rep_remarks_title)
                )
                val projectInfo = mapOf(
                    application.getString(R.string.rep_project) to (currentState.selectedBorehole?.projectId ?: "N/A"),
                    application.getString(R.string.rep_sample_no) to currentState.testInfo.sampleNo,
                    application.getString(R.string.rep_borehole) to currentState.testInfo.boreholeNo,
                    application.getString(R.string.rep_date_tested) to currentDate
                )
                val payload = SieveReportPayload(
                    projectInfo,
                    rows,
                    chartPoints,
                    classificationText,
                    currentState.testInfo.description,
                    labels,
                    specLimits
                )
                val engine = PdfReportEngine(application, profile)
                val file = engine.createCustomRendererReport("Sieve_${currentState.testInfo.sampleNo}",
                    SieveReportRenderer(payload)
                )
                _pdfFile.value = file
            } catch (e: Exception) { e.printStackTrace() } finally { _isGeneratingPdf.value = false }
        }
    }

    // ✅ تم إضافة هذه الدالة لإعادة ضبط الحالة بعد فتح الملف
    fun onPdfOpened() {
        _pdfFile.value = null
    }

    fun onSampleTypeChange(type: SampleType) {
        val newSieves = if (type == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet()
        _uiState.update { it.copy(sampleType = type, sieves = newSieves, result = null) }
    }
    fun updateSpec(spec: SieveSpecification?) { _uiState.update { it.copy(selectedSpec = spec) } }
    fun showCustomSpecDialog(show: Boolean) { _uiState.update { it.copy(showingCustomSpecDialog = show) } }
    fun saveCustomSpec(name: String, limits: List<SieveSpecLimit>) {
        val newSpec = SieveSpecification(UUID.randomUUID().toString(), name, limits, true)
        _uiState.update { it.copy(customSpecs = it.customSpecs + newSpec, selectedSpec = newSpec, showingCustomSpecDialog = false) }
    }
    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(bh: Borehole) { _uiState.update { it.copy(selectedBorehole = bh, testInfo = it.testInfo.copy(boreholeNo = bh.name)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null) } }
    fun onTestInfoChange(info: TestInfo) { _uiState.update { it.copy(testInfo = info) } }
    fun onParamsChange(params: ClassificationParameters) = updateParameters(params)
}