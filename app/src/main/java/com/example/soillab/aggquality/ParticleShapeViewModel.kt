package com.example.soillab.aggquality

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.BaseReportViewModel
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.aggquality.repo.AggregateQualityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.*
import kotlin.random.Random
import javax.inject.Inject

data class ParticleShapeUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val data: ParticleShapeData = ParticleShapeData(),
    val result: ParticleShapeResult? = null,
    val isLoading: Boolean = false,
    val isCalculated: Boolean = false
)

@HiltViewModel
class ParticleShapeViewModel @Inject constructor(
    private val repository: AggregateQualityRepository,
    private val pdfEngine: PdfReportEngine,
    private val profileRepository: ProfileRepository,
    private val profileDao: OrganizationProfileDao,
    userManager: UserManager,
    @ApplicationContext private val context: Context,
    projectDao: ProjectDao,
    reportDao: ReportDao,
    override val reportSummaryDao: ReportSummaryDao,
    savedStateHandle: SavedStateHandle
) : BaseReportViewModel<ParticleShapeTest, ParticleShapeUiState>(savedStateHandle, userManager, projectDao, reportDao, reportSummaryDao) {

    private val _uiState = MutableStateFlow(ParticleShapeUiState())
    val uiState: StateFlow<ParticleShapeUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val _calculationTrigger = MutableSharedFlow<Unit>(replay = 1)

    init {
        loadInitialData()
        setupCalculationDebounce()
    }

    @OptIn(FlowPreview::class)
    private fun setupCalculationDebounce() {
        _calculationTrigger
            .debounce(300)
            .onEach { performCalculation() }
            .launchIn(viewModelScope)
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            if (isNewReport) {
                val newInfo = createNewTestInfo()
                val initialBoreholeId = if (boreholeId == "new") null else boreholeId
                _uiState.update {
                    it.copy(
                        testId = UUID.randomUUID().toString(),
                        boreholeId = initialBoreholeId,
                        testInfo = newInfo,
                        isLoading = false
                    )
                }
            } else {
                val testDetails = repository.getParticleShapeTest(reportId, currentUserId)
                if (testDetails != null) {
                    _uiState.update {
                        it.copy(
                            testId = testDetails.testId,
                            boreholeId = testDetails.boreholeId,
                            testInfo = testDetails.testInfo,
                            data = testDetails.data,
                            result = testDetails.result,
                            isLoading = false,
                            isCalculated = true
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit(context.getString(R.string.error_report_not_found))
                }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }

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

    fun onDataChange(newData: ParticleShapeData) {
        _uiState.update { it.copy(data = newData) }
        calculate()
    }

    fun calculate() {
        viewModelScope.launch { _calculationTrigger.emit(Unit) }
    }

    private fun performCalculation() {
        val state = _uiState.value
        val data = state.data
        if (data.initialWeight.toDoubleOrNull() != null && data.weightExceedingRatio.toDoubleOrNull() != null) {
            val result = AggregateQualityCalculator.calculateParticleShape(data)
            _uiState.update { it.copy(result = result, isCalculated = true) }
        }
    }

    fun loadExampleData() {
        val type = if (Random.nextBoolean()) ParticleShapeType.FLAKY else ParticleShapeType.ELONGATED
        val init = 5000.0 + Random.nextDouble(0.0, 1000.0)
        val loss = init * Random.nextDouble(0.1, 0.25)
        val newData = ParticleShapeData(
            particleType = type,
            initialWeight = String.format(Locale.US, "%.1f", init),
            weightExceedingRatio = String.format(Locale.US, "%.1f", loss)
        )
        _uiState.update {
            it.copy(
                data = newData,
                testInfo = it.testInfo.copy(
                    sampleNo = "PS-EXP-${Random.nextInt(100)}",
                    sampleDescription = "${type.name} Index Test (Example)",
                    depth = "1.5m"
                )
            )
        }
        calculate()
    }

    override fun createSummary(report: ParticleShapeTest): ReportSummary {
        val result = report.result
        val summaryText = if (result != null) {
            "${report.data.particleType.name}: ${String.format(Locale.US, "%.1f", result.percentExceedingRatio)}%"
        } else "No results"

        return createReportSummary(
            reportId = report.testId,
            testType = AppScreen.PARTICLE_SHAPE_TEST.name,
            sampleNo = report.testInfo.sampleNo,
            testDate = report.testInfo.testDate,
            summaryText = summaryText,
            boreholeId = report.boreholeId
        )
    }

    fun saveReport() {
        val state = _uiState.value
        val currentResult = state.result

        if (currentResult == null) {
            viewModelScope.launch { _userMessage.emit(context.getString(R.string.error_fill_info_and_compute)) }
            return
        }

        val testEntity = ParticleShapeTest(
            testId = state.testId,
            userId = currentUserId,
            boreholeId = state.boreholeId,
            testInfo = state.testInfo,
            data = state.data,
            result = state.result
        )

        executeSave(testEntity) { report ->
            repository.saveParticleShapeTest(report)
            _userMessage.emit(context.getString(R.string.report_saved_success))
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val bhId = safeBoreholeId ?: state.boreholeId
                val borehole = if (bhId != null) projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() else null
                val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).firstOrNull() }

                val finalBorehole = borehole ?: Borehole(UUID.randomUUID().toString(), currentUserId, UUID.randomUUID().toString(), state.testInfo.boreholeNo.ifEmpty { "N/A" }, null, null, null)
                val finalProject = project ?: Project(UUID.randomUUID().toString(), currentUserId, state.testInfo.projectName.ifEmpty { "General Project" }, state.testInfo.clientName.ifEmpty { "Client Name" }, state.testInfo.location.ifEmpty { null })

                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                val userProfile = profileRepository.userProfile.value

                val particleShapeTest = ParticleShapeTest(
                    testId = state.testId,
                    userId = currentUserId,
                    boreholeId = bhId,
                    testInfo = state.testInfo,
                    data = state.data,
                    result = state.result
                )

                val tempFile = File(context.cacheDir, "ParticleShape_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateParticleShapeReport(finalProject, finalBorehole, particleShapeTest, profile, userProfile, tempFile)

                val publicUri = saveFileToPublicDownloads(tempFile, "PS_Report_${state.testInfo.sampleNo}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError(context.getString(R.string.error_failed_to_save_pdf)) }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "An error occurred") }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, context.getString(R.string.mime_type_pdf))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
