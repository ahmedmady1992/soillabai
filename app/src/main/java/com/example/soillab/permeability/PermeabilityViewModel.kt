package com.example.soillab.permeability

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.permeability.repo.PermeabilityRepository
import com.example.soillab.project.Borehole
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.log10

data class PermeabilityUiState(
    val report: PermeabilityReport = PermeabilityReport(),
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class PermeabilityViewModel @Inject constructor(
    private val permeabilityRepository: PermeabilityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<PermeabilityReport, PermeabilityUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(PermeabilityUiState())
    val uiState: StateFlow<PermeabilityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        loadInitialData()
    }
    
    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                _uiState.update {
                    it.copy(
                        report = PermeabilityReport(
                            id = UUID.randomUUID().toString(),
                            boreholeId = boreholeId,
                            testInfo = newInfo
                        ),
                        isLoading = false
                    )
                }
            } else {
                permeabilityRepository.getReportById(reportId)?.let { report ->
                    val borehole = report.boreholeId?.takeIf { it.isNotBlank() }?.let { id ->
                        projectDao.getBoreholeById(id)
                    }
                    _uiState.update { it.copy(report = report, isLoading = false, isCalculated = report.result != null, selectedBorehole = borehole) }
                } ?: _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    //region UI Event Handlers
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(report = it.report.copy(testInfo = newInfo)) }
    }

    fun onTestTypeChange(type: PermeabilityTestType) {
        _uiState.update { it.copy(report = it.report.copy(testType = type, result = null), isCalculated = false) }
    }

    fun onConstHeadInputChanged(l: String = _uiState.value.report.data.constHeadSampleLength, a: String = _uiState.value.report.data.constHeadSampleArea, h: String = _uiState.value.report.data.constHeadHeadDiff, t: String = _uiState.value.report.data.constHeadTime, q: String = _uiState.value.report.data.constHeadQuantity) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(data = state.report.data.copy(constHeadSampleLength = l, constHeadSampleArea = a, constHeadHeadDiff = h, constHeadTime = t, constHeadQuantity = q), result = null), isCalculated = false)
        }
    }

    fun onFallHeadInputChanged(sampleLength: String = _uiState.value.report.data.fallHeadSampleLength, sampleArea: String = _uiState.value.report.data.fallHeadSampleArea, standpipeArea: String = _uiState.value.report.data.fallHeadStandpipeArea, initialHead: String = _uiState.value.report.data.fallHeadInitialHead, finalHead: String = _uiState.value.report.data.fallHeadFinalHead, time: String = _uiState.value.report.data.fallHeadTime) {
        _uiState.update { state ->
            state.copy(report = state.report.copy(data = state.report.data.copy(fallHeadSampleLength = sampleLength, fallHeadSampleArea = sampleArea, fallHeadStandpipeArea = standpipeArea, fallHeadInitialHead = initialHead, fallHeadFinalHead = finalHead, fallHeadTime = time), result = null), isCalculated = false)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update { 
            it.copy(
                selectedBorehole = borehole,
                report = it.report.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    testInfo = it.report.testInfo.copy(
                        boreholeNo = borehole.boreholeName
                    )
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update { 
            it.copy(
                selectedBorehole = null,
                report = it.report.copy(
                    boreholeId = "",
                    testInfo = it.report.testInfo.copy(
                        boreholeNo = ""
                    )
                )
            )
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                // TODO: Implement actual PDF export using pdfEngine
                onError(context.getString(R.string.feature_under_development))
            } catch (e: Exception) {
                onError(e.message ?: "Unknown error")
            }
        }
    }
    //endregion

    fun calculatePermeability() {
        val state = _uiState.value.report
        val resultK = if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
            val constHeadParams = listOf(state.data.constHeadQuantity, state.data.constHeadSampleLength, state.data.constHeadSampleArea, state.data.constHeadHeadDiff, state.data.constHeadTime).map { it.toDoubleOrNull() }
            val q = constHeadParams[0]
            val l = constHeadParams[1]
            val a = constHeadParams[2]
            val h = constHeadParams[3]
            val t = constHeadParams[4]
            if (listOf(q, l, a, h, t).all { it != null } && a!! > 0 && h!! > 0 && t!! > 0) (q!! * l!!) / (a * h * t) else null
        } else {
            val fallHeadParams = listOf(state.data.fallHeadStandpipeArea, state.data.fallHeadSampleLength, state.data.fallHeadSampleArea, state.data.fallHeadTime, state.data.fallHeadInitialHead, state.data.fallHeadFinalHead).map { it.toDoubleOrNull() }
            val standpipeArea = fallHeadParams[0]
            val sampleLength = fallHeadParams[1]
            val sampleArea = fallHeadParams[2]
            val time = fallHeadParams[3]
            val initialHead = fallHeadParams[4]
            val finalHead = fallHeadParams[5]

            if (listOf(standpipeArea, sampleLength, sampleArea, time, initialHead, finalHead).all { it != null }) {
                val nonNullStandpipeArea = requireNotNull(standpipeArea)
                val nonNullSampleLength = requireNotNull(sampleLength)
                val nonNullSampleArea = requireNotNull(sampleArea)
                val nonNullTime = requireNotNull(time)
                val nonNullInitialHead = requireNotNull(initialHead)
                val nonNullFinalHead = requireNotNull(finalHead)

                if (nonNullSampleArea > 0 && nonNullTime > 0 && nonNullFinalHead > 0 && nonNullInitialHead > nonNullFinalHead) {
                    2.303 * (nonNullStandpipeArea * nonNullSampleLength) / (nonNullSampleArea * nonNullTime) * log10(nonNullInitialHead / nonNullFinalHead)
                } else {
                    null
                }
            } else {
                null
            }
        }

        viewModelScope.launch {
            if (resultK != null) {
                _uiState.update { it.copy(report = it.report.copy(result = PermeabilityResult(resultK)), isCalculated = true) }
            } else {
                _userMessage.emit(context.getString(R.string.error_invalid_numbers))
                _uiState.update { it.copy(report = it.report.copy(result = null), isCalculated = false) }
            }
        }
    }

    override fun createSummary(report: PermeabilityReport): ReportSummary {
        val result = report.result ?: throw IllegalStateException("Cannot create summary without a result")
        val summaryText = "K: ${String.format(Locale.US, "%.2E", result.permeability)} cm/s"
        
        return ReportSummary(
            reportId = report.id,
            boreholeId = report.boreholeId,
            testType = AppScreen.PERMEABILITY.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText
        )
    }

    fun saveReport() {
        val reportToSave = _uiState.value.report
        if (reportToSave.result == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        executeSave(reportToSave) {
            permeabilityRepository.saveReport(it)
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.success_report_saved)) }
        }
    }
}
