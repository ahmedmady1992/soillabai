package com.example.soillab.cbr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.project.ProjectDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.reports.BaseReportViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

// --- UI State Structures for Both Test Types ---

data class CbrUiState(
    val testType: CbrTestType = CbrTestType.DESIGN,
    val testInfo: TestInfo = TestInfo(),
    val boreholeId: String? = null,
    val isApproved: Boolean = false,
    val isLoading: Boolean = false,
    val singleChartBitmap: Bitmap? = null,
    val designChartBitmap: Bitmap? = null,
    val singleSampleState: SingleSampleState = SingleSampleState(),
    val designState: DesignState = DesignState()
)

data class SingleSampleState(
    val testId: String = UUID.randomUUID().toString(),
    val points: List<CbrUiDataPoint> = emptyList(),
    val result: CBRCalculationResult? = null,
    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "2.27",
    var soakingTime: String = "4",
    var provingRingFactor: String = "1.0",
    val penetrationInput: String = "",
    val dialReadingInput: String = ""
)

data class DesignState(
    val designTestId: String = UUID.randomUUID().toString(),
    val proctorMDD: String = "",
    val targetCompaction: String = "95",
    val specimens: List<SpecimenState> = listOf(
        SpecimenState(blowCount = 10),
        SpecimenState(blowCount = 30),
        SpecimenState(blowCount = 65)
    ),
    val activeSpecimenIndex: Int = 0,
    val designCbrResult: Double? = null,
    val targetDensityResult: Double? = null
)

data class SpecimenState(
    val specimenId: String = UUID.randomUUID().toString(),
    val blowCount: Int,
    val achievedDryDensity: String = "",
    val moistureContent: String = "",
    val points: List<CbrUiDataPoint> = emptyList(),
    val result: CBRCalculationResult? = null,
    val penetrationInput: String = "",
    val dialReadingInput: String = ""
)

enum class CbrTestType { SINGLE, DESIGN }


@HiltViewModel
class CBRViewModel @Inject constructor(
    private val cbrRepository: CbrRepository,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<CbrTest, CbrUiState>(savedStateHandle, projectDao, reportDao) {

    private val _uiState = MutableStateFlow(CbrUiState())
    val uiState: StateFlow<CbrUiState> = _uiState.asStateFlow()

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
                        boreholeId = safeBoreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                cbrRepository.getTestById(reportId)?.let { testDetails ->
                    _uiState.update {
                        it.copy(
                            singleSampleState = testDetails.toSingleSampleUiState(),
                            testInfo = testDetails.test.testInfo,
                            boreholeId = testDetails.test.boreholeId,
                            isApproved = testDetails.test.isApproved,
                            testType = CbrTestType.SINGLE,
                            isLoading = false
                        )
                    }
                } ?: run {
                    cbrRepository.getDesignTestById(reportId)?.let { designDetails ->
                        _uiState.update {
                             it.copy(
                                 designState = DesignState(
                                     designTestId = designDetails.designTest.designTestId,
                                     proctorMDD = designDetails.designTest.proctorMDD.toString(),
                                     targetCompaction = designDetails.designTest.targetCompactionPercent.toString(),
                                     specimens = designDetails.specimens.map { s -> 
                                         SpecimenState(
                                             specimenId = s.specimen.specimenId,
                                             blowCount = s.specimen.blowCount,
                                             achievedDryDensity = s.specimen.achievedDryDensity.toString(),
                                             moistureContent = s.specimen.moistureContent.toString(),
                                             points = s.points.map { p -> p.toUiModel() },
                                             result = s.specimen.result.toCalculationResult()
                                         )
                                     },
                                     designCbrResult = designDetails.designTest.designCbrValue,
                                     targetDensityResult = designDetails.designTest.targetDryDensity
                                 ),
                                 testInfo = designDetails.designTest.testInfo,
                                 boreholeId = designDetails.designTest.boreholeId,
                                 isApproved = designDetails.designTest.isApproved,
                                 testType = CbrTestType.DESIGN,
                                 isLoading = false
                             )
                        }
                    } ?: _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun onTestTypeChange(testType: CbrTestType) = _uiState.update { it.copy(testType = testType) }

    fun onBoreholeSelected(project: Project, borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                )
            )
        }
    }

    fun onBoreholeCreated(borehole: Borehole) {
        _uiState.update {
            it.copy(
                boreholeId = borehole.boreholeId.toString(),
                testInfo = it.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                )
            )
        }
    }

    fun onTestInfoChange(info: TestInfo) = _uiState.update { it.copy(testInfo = info) }

    fun onSingleProvingRingFactorChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(provingRingFactor = value)) }
    fun onSingleMoistureChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(moistureContent = value)) }
    fun onSingleDensityChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(dryDensity = value)) }
    fun onSinglePenetrationChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(penetrationInput = value)) }
    fun onSingleDialReadingChange(value: String) = _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(dialReadingInput = value)) }

    fun addSinglePoint() {
        val state = _uiState.value.singleSampleState
        if (state.penetrationInput.toDoubleOrNull() == null || state.dialReadingInput.toDoubleOrNull() == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_numbers)) }
            return
        }
        val newPoint = CbrUiDataPoint((state.points.maxOfOrNull { it.id } ?: 0) + 1, state.penetrationInput, state.dialReadingInput)
        _uiState.update {
            val updatedPoints = (it.singleSampleState.points + newPoint).sortedBy { p -> p.penetration.toDouble() }
            it.copy(singleSampleState = it.singleSampleState.copy(points = updatedPoints, penetrationInput = "", dialReadingInput = ""))
        }
    }

    fun removeSinglePoint(point: CbrUiDataPoint) = _uiState.update {
        it.copy(singleSampleState = it.singleSampleState.copy(points = it.singleSampleState.points.filter { p -> p.id != point.id }))
    }

    fun onProctorMDDChange(value: String) = _uiState.update { it.copy(designState = it.designState.copy(proctorMDD = value)) }
    fun onTargetCompactionChange(value: String) = _uiState.update { it.copy(designState = it.designState.copy(targetCompaction = value)) }
    fun onActiveSpecimenChange(index: Int) = _uiState.update { it.copy(designState = it.designState.copy(activeSpecimenIndex = index)) }

    fun onSpecimenAchievedDryDensityChange(index: Int, value: String) = _uiState.update { state ->
        val updated = state.designState.specimens.toMutableList(); updated[index] = updated[index].copy(achievedDryDensity = value)
        state.copy(designState = state.designState.copy(specimens = updated))
    }
    fun onSpecimenMoistureContentChange(index: Int, value: String) = _uiState.update { state ->
        val updated = state.designState.specimens.toMutableList(); updated[index] = updated[index].copy(moistureContent = value)
        state.copy(designState = state.designState.copy(specimens = updated))
    }
    fun onSpecimenPenetrationChange(value: String) = _uiState.update { state ->
        val updated = state.designState.specimens.toMutableList(); val idx = state.designState.activeSpecimenIndex
        updated[idx] = updated[idx].copy(penetrationInput = value); state.copy(designState = state.designState.copy(specimens = updated))
    }
    fun onSpecimenDialReadingChange(value: String) = _uiState.update { state ->
        val updated = state.designState.specimens.toMutableList(); val idx = state.designState.activeSpecimenIndex
        updated[idx] = updated[idx].copy(dialReadingInput = value); state.copy(designState = state.designState.copy(specimens = updated))
    }
    fun addSpecimenPoint() {
        val state = _uiState.value; val idx = state.designState.activeSpecimenIndex; val spec = state.designState.specimens[idx]
        if (spec.penetrationInput.toDoubleOrNull() == null || spec.dialReadingInput.toDoubleOrNull() == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_numbers)) }; return
        }
        val newPoint = CbrUiDataPoint((spec.points.maxOfOrNull { it.id } ?: 0) + 1, spec.penetrationInput, spec.dialReadingInput)
        _uiState.update {
            val updated = it.designState.specimens.toMutableList(); val pts = (updated[idx].points + newPoint).sortedBy { p -> p.penetration.toDouble() }
            updated[idx] = updated[idx].copy(points = pts, penetrationInput = "", dialReadingInput = ""); it.copy(designState = it.designState.copy(specimens = updated))
        }
    }
    fun removeSpecimenPoint(point: CbrUiDataPoint) = _uiState.update {
        val updated = it.designState.specimens.toMutableList(); val idx = it.designState.activeSpecimenIndex
        updated[idx] = updated[idx].copy(points = updated[idx].points.filter { p -> p.id != point.id }); it.copy(designState = it.designState.copy(specimens = updated))
    }

    fun loadExampleData() {
        viewModelScope.launch { if (_uiState.value.testType == CbrTestType.SINGLE) loadSingleSampleExample() else loadDesignExampleData() }
    }

    private fun loadSingleSampleExample() {
        val examplePoints = listOf(
            CbrUiDataPoint(1, "0.64", "8"),
            CbrUiDataPoint(2, "1.27", "19"),
            CbrUiDataPoint(3, "1.91", "35"),
            CbrUiDataPoint(4, "2.54", "52"),
            CbrUiDataPoint(5, "3.81", "78"),
            CbrUiDataPoint(6, "5.08", "99"),
            CbrUiDataPoint(7, "7.62", "125"),
            CbrUiDataPoint(8, "10.16", "143"),
            CbrUiDataPoint(9, "12.7", "155")
        )
        _uiState.update {
            it.copy(
                singleSampleState = it.singleSampleState.copy(
                    moistureContent = "12.8",
                    dryDensity = "1.95",
                    provingRingFactor = "4.88",
                    points = examplePoints
                ),
                testInfo = it.testInfo.copy(sampleNo = "CBR-EX-01")
            )
        }
        compute()
    }

    private fun loadDesignExampleData() {
        _uiState.update {
            it.copy(
                singleSampleState = it.singleSampleState.copy(provingRingFactor = "4.88"),
                designState = it.designState.copy(
                    proctorMDD = "2.05",
                    targetCompaction = "98",
                    specimens = listOf(
                        SpecimenState(
                            blowCount = 10,
                            achievedDryDensity = "1.90",
                            moistureContent = "12.5",
                            points = listOf(
                                CbrUiDataPoint(1, "0.64", "10"),
                                CbrUiDataPoint(2, "1.27", "18"),
                                CbrUiDataPoint(3, "1.91", "25"),
                                CbrUiDataPoint(4, "2.54", "32"),
                                CbrUiDataPoint(5, "3.81", "45"),
                                CbrUiDataPoint(6, "5.08", "56"),
                                CbrUiDataPoint(7, "7.62", "72")
                            )
                        ),
                        SpecimenState(
                            blowCount = 30,
                            achievedDryDensity = "2.02",
                            moistureContent = "12.4",
                            points = listOf(
                                CbrUiDataPoint(1, "0.64", "22"),
                                CbrUiDataPoint(2, "1.27", "40"),
                                CbrUiDataPoint(3, "1.91", "58"),
                                CbrUiDataPoint(4, "2.54", "75"),
                                CbrUiDataPoint(5, "3.81", "105"),
                                CbrUiDataPoint(6, "5.08", "130"),
                                CbrUiDataPoint(7, "7.62", "165")
                            )
                        ),
                        SpecimenState(
                            blowCount = 65,
                            achievedDryDensity = "2.10",
                            moistureContent = "12.3",
                            points = listOf(
                                CbrUiDataPoint(1, "0.64", "45"),
                                CbrUiDataPoint(2, "1.27", "80"),
                                CbrUiDataPoint(3, "1.91", "115"),
                                CbrUiDataPoint(4, "2.54", "148"),
                                CbrUiDataPoint(5, "3.81", "200"),
                                CbrUiDataPoint(6, "5.08", "245"),
                                CbrUiDataPoint(7, "7.62", "310")
                            )
                        )
                    )
                ),
                testInfo = it.testInfo.copy(sampleNo = "CBR-DESIGN-EX-01")
            )
        }
        compute()
    }

    fun compute() {
        viewModelScope.launch { if (_uiState.value.testType == CbrTestType.DESIGN) computeDesignCBR() else computeSingleCBR() }
    }

    private fun computeSingleCBR() {
        val state = _uiState.value.singleSampleState; val factor = state.provingRingFactor.toDoubleOrNull() ?: 1.0
        val points = state.points.mapNotNull { p -> p.penetration.toDoubleOrNull()?.let { pen -> p.load.toDoubleOrNull()?.let { load -> CBRDataPoint(pen, load * factor) } } }
        if (points.size < 2) { viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_at_least_two_points)) }; return }
        val (result, _) = CBRCalculator.calculate(points, CBRTestParameters())
        _uiState.update { it.copy(singleSampleState = it.singleSampleState.copy(result = result)) }
    }

    private fun computeDesignCBR() {
        val designState = _uiState.value.designState; val proctorMDD = designState.proctorMDD.toDoubleOrNull(); val targetCompaction = designState.targetCompaction.toDoubleOrNull()
        val factor = _uiState.value.singleSampleState.provingRingFactor.toDoubleOrNull() ?: 1.0
        if (proctorMDD == null || targetCompaction == null) { viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_invalid_proctor_values)) }; return }
        val updated = mutableListOf<SpecimenState>()
        for (spec in designState.specimens) {
            val points = spec.points.mapNotNull { p -> p.penetration.toDoubleOrNull()?.let { pen -> p.load.toDoubleOrNull()?.let { load -> CBRDataPoint(pen, load * factor) } } }
            if (points.size < 2) { updated.add(spec.copy(result = null)); continue }
            val (result, _) = CBRCalculator.calculate(points, CBRTestParameters()); updated.add(spec.copy(result = result))
        }
        val specResults = updated.mapNotNull { s -> s.result?.finalCbrValue?.let { cbr -> s.achievedDryDensity.toDoubleOrNull()?.let { dens -> DesignCbrCalculator.SpecimenResult(dens, cbr) } } }
        if (specResults.size < 2) { viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_all_specimens_need_calculation)) }; _uiState.update { it.copy(designState = it.designState.copy(specimens = updated)) }; return }
        val targetDensity = (targetCompaction / 100.0) * proctorMDD; val designCbr = DesignCbrCalculator.calculate(specResults, targetDensity)
        _uiState.update { it.copy(designState = it.designState.copy(specimens = updated, designCbrResult = designCbr, targetDensityResult = targetDensity)) }
    }
    
    fun setDesignChartBitmap(bitmap: Bitmap) = _uiState.update { it.copy(designChartBitmap = bitmap) }
    fun setSingleChartBitmap(bitmap: Bitmap) = _uiState.update { it.copy(singleChartBitmap = bitmap) }


    fun saveReport() {
        val state = _uiState.value; val bhId = safeBoreholeId ?: state.boreholeId
        if (bhId == null) { viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_select_borehole)) }; return }
        viewModelScope.launch {
            try {
                if (state.testType == CbrTestType.SINGLE) {
                    val result = state.singleSampleState.result ?: throw Exception(context.getString(R.string.error_fill_info_and_compute))
                    val entity = state.singleSampleState.toEntity(bhId, state.testInfo)
                    cbrRepository.saveTest(entity, state.singleSampleState.points.toEntities(entity.testId), result.toDbEntity(entity.testId))
                    reportDao.insertReportSummary(createSummary(entity))
                } else {
                    val entity = state.designState.toEntity(bhId, state.testInfo)
                    cbrRepository.saveDesignTest(entity, state.designState.specimens.map { it.toSpecimenWithPoints(entity.designTestId) })
                    reportDao.insertReportSummary(createDesignSummary(entity))
                }
                _userMessage.emit(context.getString(R.string.report_saved_success))
            } catch (e: Exception) { _userMessage.emit(e.message ?: context.getString(R.string.error_saving_report)) }
        }
    }

    override fun createSummary(report: CbrTest): ReportSummary = ReportSummary(report.testId, report.boreholeId, "CBR", report.testInfo.sampleNo, report.testInfo.testDate, System.currentTimeMillis(), _uiState.value.singleSampleState.result?.let { "CBR: ${String.format(Locale.US, "%.1f", it.finalCbrValue)}%" } ?: "No results")

    private fun createDesignSummary(test: DesignCbrTest): ReportSummary = ReportSummary(test.designTestId, test.boreholeId, "Design CBR", test.testInfo.sampleNo, test.testInfo.testDate, System.currentTimeMillis(), "Design CBR: ${String.format(Locale.US, "%.1f", test.designCbrValue ?: 0.0)}%")

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value; val bhId = safeBoreholeId ?: state.boreholeId ?: throw Exception(context.getString(R.string.error_select_borehole))
                val borehole = projectDao.getBoreholeById(bhId) ?: throw Exception(context.getString(R.string.error_borehole_not_found))
                val project = projectDao.getProjectById(borehole.projectId) ?: throw Exception(context.getString(R.string.error_project_not_found))
                val tempFile = File(context.cacheDir, "CBR_${System.currentTimeMillis()}.pdf")
                val factor = state.singleSampleState.provingRingFactor
                if (state.testType == CbrTestType.SINGLE) {
                    val details = cbrRepository.getTestById(state.singleSampleState.testId) ?: throw Exception(context.getString(R.string.error_fill_info_and_compute))
                    CBRReportRenderer.renderToPdf(details, project, borehole, state.singleChartBitmap, tempFile)
                } else {
                    val details = cbrRepository.getDesignTestById(state.designState.designTestId) ?: throw Exception(context.getString(R.string.error_fill_info_and_compute))
                    CBRReportRenderer.renderDesignToPdf(details, project, borehole, state.designChartBitmap, factor, tempFile)
                }
                val pubUri = saveFileToPublicDownloads(tempFile, if (state.testType == CbrTestType.SINGLE) "CBR_Report_${state.testInfo.sampleNo}.pdf" else "Design_CBR_Report_${state.testInfo.sampleNo}.pdf")
                if (pubUri != null) launch(Dispatchers.Main) { onComplete(pubUri) } else throw Exception(context.getString(R.string.error_failed_save_pdf))
            } catch (e: Exception) { launch(Dispatchers.Main) { onError(e.message ?: context.getString(R.string.error_unknown)) } }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        return try {
            val cv = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, fileName); put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf"); if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab") }
            context.contentResolver.insert(MediaStore.Files.getContentUri("external"), cv)?.also { uri -> context.contentResolver.openOutputStream(uri)?.use { os -> FileInputStream(tempFile).use { it.copyTo(os) } } }
        } catch (e: Exception) { null }
    }
}
