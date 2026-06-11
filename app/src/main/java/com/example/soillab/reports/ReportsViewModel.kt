package com.example.soillab.reports

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import com.example.soillab.cbr.CBRReportRenderer
import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.data.*
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import com.example.soillab.liquidlimittest.toUiModel
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.proctor.ProctorReportResult
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.sieveanalysis.Sieve
import com.example.soillab.sieveanalysis.SieveLogic
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.sync.FirestoreSyncManager
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import javax.inject.Inject
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.correction.repo.OversizeCorrectionRepository
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.specificgravity.GsTestType
import com.example.soillab.specificgravity.GsCoarseSoilData
import com.example.soillab.aggquality.toCore
import com.example.soillab.aggquality.toUiState
import com.example.soillab.aggregate.AggregateSgTestWithDetails
import com.example.soillab.aggregate.UnitWeightTestWithDetails

enum class ReportCategory { ALL, SOIL, ASPHALT, AGGREGATE }

data class ReportsUiState(
    val recentReports: List<ReportSummary> = emptyList(),
    val filteredReports: List<ReportSummary> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ReportCategory = ReportCategory.ALL,
    val selectedReportForPreview: ReportSummary? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportDao: ReportDao,
    private val userManager: UserManager,
    private val atterbergDao: AtterbergDao,
    private val sieveDao: SieveDao,
    private val proctorDao: ProctorDao,
    private val cbrDao: CbrDao,
    private val sandConeDao: SandConeDao,
    private val specificGravityDao: SpecificGravityDao,
    private val aggregateReportDao: AggregateReportDao,
    private val hydrometerDao: HydrometerDao,
    private val unconfinedTestDao: UnconfinedTestDao,
    private val directShearDao: DirectShearDao,
    private val triaxialTestDao: TriaxialTestDao,
    private val consolidationTestDao: ConsolidationTestDao,
    private val permeabilityDao: PermeabilityDao,
    private val materialStrengthDao: MaterialStrengthDao,
    private val resilientModulusDao: ResilientModulusDao,
    private val fwdDao: FwdDao,
    private val oversizeCorrectionDao: OversizeCorrectionDao,
    private val laAbrasionDao: LaAbrasionDao,
    private val particleShapeDao: ParticleShapeDao,
    private val soundnessDao: SoundnessDao,
    private val clayLumpsDao: ClayLumpsDao,
    private val sandEquivalentDao: SandEquivalentDao,
    private val dcpDao: DcpDao,
    private val syncManager: FirestoreSyncManager,
    private val cbrRepository: CbrRepository,
    private val proctorRepository: ProctorRepository,
    private val atterbergRepository: AtterbergRepository,
    private val sieveRepository: SieveRepository,
    private val sieveLogic: SieveLogic,
    private val pdfEngine: PdfReportEngine,
    private val profileDao: OrganizationProfileDao,
    private val profileRepository: ProfileRepository,
    private val projectDao: ProjectDao,
    private val asphaltDao: com.example.soillab.asphalt.common.AsphaltDao,
    private val relativeDensityDao: com.example.soillab.data.RelativeDensityDao
) : ViewModel() {

    private val currentUserId: String
        get() = userManager.userId ?: ""

    private val _exportLoading = MutableStateFlow<String?>(null)
    val exportLoading = _exportLoading.asStateFlow()

    private val hiddenTestTypes = setOf(AppScreen.FWD.name, AppScreen.MATERIAL_STRENGTH.name)

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(ReportCategory.ALL)
    private val _selectedReportForPreview = MutableStateFlow<ReportSummary?>(null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val allReports = userManager.userIdFlow.flatMapLatest { userId ->
        val uid = userId ?: ""
        reportDao.getAllRecentSummaries(uid)
            .map { summaries -> summaries.filter { it.testType !in hiddenTestTypes } }
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        allReports,
        _searchQuery,
        _selectedCategory,
        _selectedReportForPreview
    ) { reports, query, category, previewReport ->
        val filtered = reports.filter { report ->
            val matchesSearch = report.sampleNo.contains(query, ignoreCase = true) || 
                              report.testType.contains(query, ignoreCase = true) ||
                              report.summaryText.contains(query, ignoreCase = true)
            
            val matchesCategory = when (category) {
                ReportCategory.ALL -> true
                ReportCategory.SOIL -> report.testType in soilTests
                ReportCategory.ASPHALT -> report.testType in asphaltTests
                ReportCategory.AGGREGATE -> report.testType in aggregateTests
            }
            
            matchesSearch && matchesCategory
        }
        
        ReportsUiState(
            recentReports = reports,
            filteredReports = filtered,
            searchQuery = query,
            selectedCategory = category,
            selectedReportForPreview = previewReport,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportsUiState(isLoading = true)
    )

    private val soilTests = setOf(
        "ATTERBERG_LIMITS_TEST", "PROCTOR_TEST", "CBR_TEST", "SIEVE_ANALYSIS", 
        "HYDROMETER", "SPECIFIC_GRAVITY", "PERMEABILITY", "FIELD_DENSITY", 
        "DCP", "UNCONFINED_TEST", "DIRECT_SHEAR", "TRIAXIAL_TEST", 
        "CONSOLIDATION_TEST", "RELATIVE_DENSITY", "RESILIENT_MODULUS"
    )

    private val asphaltTests = setOf(
        "MARSHALL_TEST", "MARSHALL_DESIGN", "EXTRACTION_TEST", "GMM_TEST", 
        "SGC_TEST", "CORE_DENSITY", "SPRAY_RATE", "TSR_TEST", "EXTRACTED_SIEVE"
    )

    private val aggregateTests = setOf(
        "LA_ABRASION_TEST", "SOUNDNESS_TEST", "AGGREGATE_SG", "AGGREGATE_UNIT_WEIGHT", 
        "SAND_EQUIVALENT_TEST", "PARTICLE_SHAPE_TEST", "CLAY_LUMPS_TEST", "OVERSIZE_CORRECTION"
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateCategory(category: ReportCategory) {
        _selectedCategory.value = category
    }

    fun setPreviewReport(report: ReportSummary?) {
        _selectedReportForPreview.value = report
    }

    fun syncReportManually(summary: ReportSummary) {
        syncReport(summary)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val reportsPagingData: Flow<PagingData<ReportSummary>> = userManager.userIdFlow.flatMapLatest { userId ->
        val uid = userId ?: ""
        Pager(
            config = PagingConfig(
                pageSize = 20,
                enablePlaceholders = false,
                initialLoadSize = 20
            ),
            pagingSourceFactory = { reportDao.getAllRecentSummariesPaging(uid) }
        ).flow
    }.map { pagingData ->
        pagingData.filter { it.testType !in hiddenTestTypes }
    }.cachedIn(viewModelScope)

    fun syncReport(summary: ReportSummary) {
        viewModelScope.launch {
            val screenType = try { AppScreen.valueOf(summary.testType) } catch (_: Exception) { null }
            if (screenType == null) return@launch

            val result = when (screenType) {
                AppScreen.CBR_TEST -> cbrRepository.getTestWithDetails(summary.reportId, currentUserId).firstOrNull()?.let { 
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it) 
                }
                AppScreen.PROCTOR_TEST -> proctorRepository.getTestById(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.ATTERBERG_LIMITS_TEST -> atterbergRepository.getAtterbergTestById(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.SIEVE_ANALYSIS -> sieveRepository.getTestById(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.FIELD_DENSITY -> sandConeDao.getSandConeTest(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.SPECIFIC_GRAVITY -> specificGravityDao.getSpecificGravityTest(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.LA_ABRASION_TEST -> laAbrasionDao.getLaAbrasionTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.SOUNDNESS_TEST -> soundnessDao.getSoundnessTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.HYDROMETER -> hydrometerDao.getHydrometerTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.UNCONFINED_TEST -> unconfinedTestDao.getUnconfinedTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.DIRECT_SHEAR -> directShearDao.getDirectShearTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.TRIAXIAL_TEST -> triaxialTestDao.getTriaxialTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.CONSOLIDATION_TEST -> consolidationTestDao.getConsolidationTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.PERMEABILITY -> permeabilityDao.getPermeabilityTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.OVERSIZE_CORRECTION -> oversizeCorrectionDao.getOversizeCorrectionTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.AGGREGATE_SG -> aggregateReportDao.getAggregateSgTestById(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.AGGREGATE_UNIT_WEIGHT -> aggregateReportDao.getUnitWeightTestById(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.DCP -> dcpDao.getDcpTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.PARTICLE_SHAPE_TEST -> particleShapeDao.getParticleShapeTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.CLAY_LUMPS_TEST -> clayLumpsDao.getClayLumpsTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentDao.getSandEquivalentTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                AppScreen.RESILIENT_MODULUS -> resilientModulusDao.getResilientModulusTestWithDetails(summary.reportId, currentUserId)?.let {
                    syncManager.syncDocument("users/$currentUserId/reports", summary.reportId, it)
                }
                // Asphalt Suite Sync
                AppScreen.MARSHALL_TEST -> asphaltDao.getMarshallSpecimens(summary.reportId).let { specimens ->
                    // Simplified sync for asphalt - can be expanded to full details
                    syncManager.syncDocument("users/$currentUserId/reports/asphalt", summary.reportId, specimens)
                }
                AppScreen.EXTRACTION_TEST -> asphaltDao.getAllExtractions(currentUserId).firstOrNull()?.find { it.testId == summary.reportId }?.let {
                    syncManager.syncDocument("users/$currentUserId/reports/asphalt", summary.reportId, it)
                }
                // Generic fallback or log
                else -> null
            }

            if (result?.isSuccess == true) {
                reportDao.updateSyncStatus(summary.reportId, currentUserId, true)
            }
        }
    }

    fun exportReportToPdf(activity: Activity, summary: ReportSummary, onComplete: (Uri?, String) -> Unit) {
        val screenType = try { AppScreen.valueOf(summary.testType) } catch (_: Exception) { null }
        if (screenType == null) return

        val fileName = "${summary.testType.replace("_", " ")}_${summary.sampleNo}.pdf"

        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _exportLoading.value = summary.reportId
                try {
                    val uri = withContext(Dispatchers.IO) {
                        generatePdfInternal(activity, summary, screenType)
                    }
                    onComplete(uri, fileName)
                } catch (e: Exception) {
                    e.printStackTrace()
                    onComplete(null, fileName)
                } finally {
                    _exportLoading.value = null
                }
            }
        }
    }

    private suspend fun generatePdfInternal(activity: Activity, summary: ReportSummary, type: AppScreen): Uri? {
        val reportId = summary.reportId
        val bhId = summary.boreholeId
        
        val borehole = if (bhId != null) projectDao.getBoreholeById(bhId, currentUserId).firstOrNull() else null
        val project = borehole?.let { projectDao.getProjectById(it.projectId, currentUserId).firstOrNull() }
        
        // --- SECURE DATA RETRIEVAL FOR PDF HEADER ---
        // If the report isn't linked to a project/borehole, we try to extract info from the test itself
        val testInfo = when (type) {
            AppScreen.SIEVE_ANALYSIS -> sieveRepository.getTestById(reportId, currentUserId)?.test?.testInfo
            AppScreen.CBR_TEST -> cbrRepository.getTestWithDetails(reportId, currentUserId).firstOrNull()?.test?.testInfo
            AppScreen.PROCTOR_TEST -> proctorRepository.getTestById(reportId, currentUserId)?.test?.testInfo
            AppScreen.ATTERBERG_LIMITS_TEST -> atterbergRepository.getAtterbergTestById(reportId, currentUserId)?.test?.testInfo
            AppScreen.FIELD_DENSITY -> sandConeDao.getSandConeTest(reportId, currentUserId)?.testInfo
            AppScreen.SPECIFIC_GRAVITY -> specificGravityDao.getSpecificGravityTest(reportId, currentUserId)?.test?.testInfo
            AppScreen.OVERSIZE_CORRECTION -> oversizeCorrectionDao.getOversizeCorrectionTestById(reportId, currentUserId)?.test?.testInfo
            AppScreen.LA_ABRASION_TEST -> laAbrasionDao.getLaAbrasionTestWithDetails(reportId, currentUserId)?.testInfo
            AppScreen.SOUNDNESS_TEST -> soundnessDao.getSoundnessTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.HYDROMETER -> hydrometerDao.getHydrometerTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.UNCONFINED_TEST -> unconfinedTestDao.getUnconfinedTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.DIRECT_SHEAR -> directShearDao.getDirectShearTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.TRIAXIAL_TEST -> triaxialTestDao.getTriaxialTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.CONSOLIDATION_TEST -> consolidationTestDao.getConsolidationTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.PERMEABILITY -> permeabilityDao.getPermeabilityTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.AGGREGATE_SG -> aggregateReportDao.getAggregateSgTestById(reportId, currentUserId)?.test?.testInfo
            AppScreen.AGGREGATE_UNIT_WEIGHT -> aggregateReportDao.getUnitWeightTestById(reportId, currentUserId)?.test?.testInfo
            AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentDao.getSandEquivalentTestWithDetails(reportId, currentUserId)?.test?.testInfo
            AppScreen.PARTICLE_SHAPE_TEST -> particleShapeDao.getParticleShapeTestWithDetails(reportId, currentUserId)?.testInfo
            AppScreen.CLAY_LUMPS_TEST -> clayLumpsDao.getClayLumpsTestWithDetails(reportId, currentUserId)?.testInfo
            AppScreen.DCP -> dcpDao.getDcpTestWithDetails(reportId, currentUserId)?.test?.testInfo
            else -> null
        }

        val finalBorehole = borehole ?: Borehole(
            boreholeId = UUID.randomUUID().toString(),
            userId = currentUserId,
            projectId = UUID.randomUUID().toString(),
            boreholeName = testInfo?.boreholeNo ?: summary.boreholeId ?: "N/A",
            depth = null, latitude = null, longitude = null
        )
        val finalProject = project ?: Project(
            id = UUID.randomUUID().toString(),
            userId = currentUserId,
            projectName = testInfo?.projectName ?: "Field Site Investigation",
            clientName = testInfo?.clientName ?: "General Project",
            location = testInfo?.location
        )

        val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
        val userProfile = profileRepository.userProfile.value
        
        val tempFile = File.createTempFile("report_${reportId}_", ".pdf", activity.cacheDir)

        when (type) {
            AppScreen.SIEVE_ANALYSIS -> {
                val details = sieveRepository.getTestById(reportId, currentUserId) ?: return null
                val calc = sieveLogic.calculate(
                    details.sieves.map { Sieve(it.name, it.name, it.sizeMm, it.retainedWeight, it.isPan) },
                    details.test.parameters,
                    null
                )
                pdfEngine.generateSieveReport(finalProject, finalBorehole, details.test.parameters, calc.sieves, calc, profile, userProfile, details.test.testInfo, null, tempFile)
            }
            AppScreen.CBR_TEST -> {
                val details = cbrRepository.getTestWithDetails(reportId, currentUserId).firstOrNull() ?: return null
                CBRReportRenderer.renderToPdf(activity, details, finalProject, finalBorehole, null, tempFile)
            }
            AppScreen.PROCTOR_TEST -> {
                val details = proctorRepository.getTestById(reportId, currentUserId) ?: return null
                val reportResult = ProctorReportResult(
                    maxDryDensity = details.result?.maxDryDensity ?: 0f,
                    optimumMoistureContent = details.result?.optimumMoistureContent ?: 0f,
                    fittedCurvePoints = details.result?.fittedCurvePoints ?: emptyList(),
                    zavCurvePoints = details.result?.zavCurvePoints ?: emptyList(),
                    points = details.points.map { com.example.soillab.proctor.ProctorDataPoint(it.moistureContent, it.wetDensity, it.dryDensity) },
                    achievableDryDensity = details.result?.achievableDryDensity
                )
                pdfEngine.generateProctorReport(finalProject, finalBorehole, ProctorReport(details.test, reportResult), profile, userProfile, tempFile)
            }
            AppScreen.ATTERBERG_LIMITS_TEST -> {
                val details = atterbergRepository.getAtterbergTestById(reportId, currentUserId) ?: return null
                val report = AtterbergReport(
                    testId = details.test.testId,
                    testInfo = details.test.testInfo,
                    llSamples = details.llSamples.map { it.toUiModel() },
                    plSamples = details.plSamples.map { it.toUiModel() },
                    calculationResult = details.result,
                    project = finalProject,
                    borehole = finalBorehole
                )
                pdfEngine.generateAtterbergReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)
            }
            AppScreen.FIELD_DENSITY -> {
                val test = sandConeDao.getSandConeTest(reportId, currentUserId) ?: return null
                pdfEngine.generateSandConeReport(
                    finalProject, 
                    finalBorehole, 
                    SandConeReport(test.testInfo, test.calibrationData, test.fieldTestData, test.result), 
                    profile, 
                    userProfile, 
                    tempFile
                )
            }
            AppScreen.SPECIFIC_GRAVITY -> {
                val details = specificGravityDao.getSpecificGravityTest(reportId, currentUserId) ?: return null
                val test = details.test
                val report = SpecificGravityReport(
                    testInfo = test.testInfo,
                    testType = GsTestType.FINE_SOIL,
                    trials = details.trials.map { it.data },
                    coarseSoilData = GsCoarseSoilData(),
                    result = test.result ?: com.example.soillab.specificgravity.GsResult()
                )
                pdfEngine.generateSpecificGravityReport(finalProject, finalBorehole, report, profile, userProfile, tempFile)
            }
            AppScreen.OVERSIZE_CORRECTION -> {
                val details = oversizeCorrectionDao.getOversizeCorrectionTestById(reportId, currentUserId) ?: return null
                val test = details.test
                pdfEngine.generateOversizeCorrectionReport(finalProject, finalBorehole, OversizeCorrectionReport(test.testId, test.boreholeId, test.testInfo, test.data, test.result), profile, userProfile, tempFile)
            }
            AppScreen.LA_ABRASION_TEST -> {
                val test = laAbrasionDao.getLaAbrasionTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateLAAbrasionReport(finalProject, finalBorehole, test.toCore(), profile, userProfile, tempFile)
            }
            AppScreen.AGGREGATE_SG -> {
                val details = aggregateReportDao.getAggregateSgTestById(reportId, currentUserId) ?: return null
                val test = details.test
                pdfEngine.generateAggregateSgReport(finalProject, finalBorehole, com.example.soillab.aggregate.AggregateSgReport(test.testInfo, test.testType, test.data, test.result ?: com.example.soillab.aggregate.AggregateSgResult(0.0, 0.0, 0.0, 0.0)), profile, userProfile, tempFile)
            }
            AppScreen.AGGREGATE_UNIT_WEIGHT -> {
                val details = aggregateReportDao.getUnitWeightTestById(reportId, currentUserId) ?: return null
                val test = details.test
                pdfEngine.generateUnitWeightReport(finalProject, finalBorehole, com.example.soillab.data.UnitWeightCore(test.testId, test.userId, test.boreholeId ?: "", test.testInfo, com.example.soillab.data.UnitWeightDataCore(com.example.soillab.data.UnitWeightMethod.RODDING, details.test.data.measurePlusAggMass, details.test.data.measureMass, details.test.data.measureVolume), test.result?.let { com.example.soillab.data.UnitWeightResultCore(it.unitWeight, it.voidsPercent ?: 0.0) }), profile, userProfile, tempFile)
            }
            AppScreen.SOUNDNESS_TEST -> {
                val details = soundnessDao.getSoundnessTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateSoundnessReport(finalProject, finalBorehole, com.example.soillab.aggquality.SoundnessReport(details.test.testInfo, details.test.data, details.test.result), profile, userProfile, tempFile)
            }
            AppScreen.HYDROMETER -> {
                val details = hydrometerDao.getHydrometerTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateHydrometerReport(finalProject, finalBorehole, com.example.soillab.hydrometer.HydrometerReport(details.test.testInfo, details.test.hydrometerType, details.test.soilWeight, details.test.specificGravity, details.test.dispersingAgentCorrection, details.test.meniscusCorrection, details.test.zeroCorrection, details.test.testTemperature, details.readings.map { com.example.soillab.hydrometer.HydrometerReading(it.id, it.elapsedTime.toString(), it.hydrometerReading.toString(), it.temperature.toString()) }, details.result), profile, userProfile, tempFile)
            }
            AppScreen.SAND_EQUIVALENT_TEST -> {
                val details = sandEquivalentDao.getSandEquivalentTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateSandEquivalentReport(finalProject, finalBorehole, details, profile, userProfile, tempFile)
            }
            AppScreen.PARTICLE_SHAPE_TEST -> {
                val test = particleShapeDao.getParticleShapeTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateParticleShapeReport(finalProject, finalBorehole, test, profile, userProfile, tempFile)
            }
            AppScreen.CLAY_LUMPS_TEST -> {
                val test = clayLumpsDao.getClayLumpsTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateClayLumpsReport(finalProject, finalBorehole, com.example.soillab.aggquality.ClayLumpsReport(test.testId, test.boreholeId, test.testInfo, test.data, test.result), profile, userProfile, tempFile)
            }
            AppScreen.DCP -> {
                val details = dcpDao.getDcpTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateDcpReport(finalProject, finalBorehole, details.test.testInfo, details.readings.map { com.example.soillab.dcp.DcpReadingPoint(it.cumulativeBlows.toIntOrNull() ?: 0, it.cumulativePenetration) }, details.result ?: com.example.soillab.dcp.DcpResult(details.test.testId), profile, userProfile, tempFile)
            }
            AppScreen.UNCONFINED_TEST -> {
                val details = unconfinedTestDao.getUnconfinedTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateUnconfinedTestReport(finalProject, finalBorehole, com.example.soillab.unconfined.UnconfinedTestReport(details.test.testInfo, details.test.data, details.test.result), profile, userProfile, tempFile)
            }
            AppScreen.DIRECT_SHEAR -> {
                val details = directShearDao.getDirectShearTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateDirectShearReport(finalProject, finalBorehole, com.example.soillab.directshear.DirectShearReport(details.test.testInfo, com.example.soillab.directshear.DirectShearData(details.test.sampleType, details.test.sampleDiameter, details.test.sampleHeight, details.specimens.map { com.example.soillab.directshear.DirectShearSpecimenPoint(it.specimenNumber, it.normalStress, it.peakShearStress, it.residualShearStress) }), details.result), profile, userProfile, tempFile)
            }
            AppScreen.TRIAXIAL_TEST -> {
                val details = triaxialTestDao.getTriaxialTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateTriaxialReport(finalProject, finalBorehole, com.example.soillab.triaxial.TriaxialTestReport(details.test.testId, details.test.userId, details.test.boreholeId, details.test.testInfo, com.example.soillab.triaxial.TriaxialTestData(details.test.sampleDiameter, details.test.sampleHeight, details.specimens.map { com.example.soillab.triaxial.TriaxialSpecimenPoint(it.specimenNumber, it.confiningStress, it.deviatorStress) }), details.result?.let { com.example.soillab.triaxial.TriaxialTestResult(it.cohesion, it.frictionAngle, it.regressionPoints) }), profile, userProfile, tempFile)
            }
            AppScreen.CONSOLIDATION_TEST -> {
                val details = consolidationTestDao.getConsolidationTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateConsolidationReport(finalProject, finalBorehole, details, profile, userProfile, tempFile)
            }
            AppScreen.PERMEABILITY -> {
                val details = permeabilityDao.getPermeabilityTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generatePermeabilityReport(finalProject, finalBorehole, com.example.soillab.permeability.PermeabilityReport(details.test.testInfo, details.test.testType, details.test.data, details.test.result ?: com.example.soillab.permeability.PermeabilityResult(0.0)), profile, userProfile, tempFile)
            }
            AppScreen.RESILIENT_MODULUS -> {
                val details = resilientModulusDao.getResilientModulusTestWithDetails(reportId, currentUserId) ?: return null
                pdfEngine.generateResilientModulusReport(finalProject, finalBorehole, com.example.soillab.resilientmodulus.ResilientModulusReport(details.test.testInfo, details.test.testType, details.points.map { com.example.soillab.resilientmodulus.ModulusTestPoint(it.sequenceNo, it.confiningStress, it.cyclicStress, it.resilientDeformation_mm) }, details.result), profile, userProfile, tempFile)
            }
            AppScreen.RELATIVE_DENSITY -> {
                val test = relativeDensityDao.getRelativeDensityTest(reportId, currentUserId) ?: return null
                pdfEngine.generateRelativeDensityReport(finalProject, finalBorehole, com.example.soillab.relativesandtest.RelativeDensityReport(test.testInfo, test.data, test.result), profile, userProfile, tempFile)
            }
            else -> return null
        }

        return saveFileToPublicDownloads(activity, tempFile, "${summary.testType}_${summary.sampleNo}.pdf")
    }

    private fun saveFileToPublicDownloads(activity: Activity, tempFile: File, fileName: String): Uri? {
        val contentValues = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return activity.contentResolver.insert(android.provider.MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            activity.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }

    fun deleteReport(summary: ReportSummary) {
        viewModelScope.launch {
            reportDao.deleteReportSummary(summary.reportId, currentUserId)
            val screenType = try { AppScreen.valueOf(summary.testType) } catch (_: Exception) { null }
            if (screenType != null) {
                when (screenType) {
                    AppScreen.ATTERBERG_LIMITS_TEST -> atterbergDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.SIEVE_ANALYSIS -> sieveDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.PROCTOR_TEST -> proctorDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.CBR_TEST -> cbrDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.FIELD_DENSITY -> sandConeDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.SPECIFIC_GRAVITY -> specificGravityDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.AGGREGATE_SG -> aggregateReportDao.deleteAggregateSgTestById(summary.reportId, currentUserId)
                    AppScreen.AGGREGATE_UNIT_WEIGHT -> aggregateReportDao.deleteUnitWeightTestById(summary.reportId, currentUserId)
                    AppScreen.HYDROMETER -> hydrometerDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.UNCONFINED_TEST -> unconfinedTestDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.DIRECT_SHEAR -> directShearDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.TRIAXIAL_TEST -> triaxialTestDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.CONSOLIDATION_TEST -> consolidationTestDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.MATERIAL_STRENGTH -> materialStrengthDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.PERMEABILITY -> permeabilityDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.CLAY_LUMPS_TEST -> clayLumpsDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.LA_ABRASION_TEST -> laAbrasionDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.PARTICLE_SHAPE_TEST -> particleShapeDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.SOUNDNESS_TEST -> soundnessDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.DCP -> dcpDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.FWD -> fwdDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.OVERSIZE_CORRECTION -> oversizeCorrectionDao.deleteTestById(summary.reportId, currentUserId)
                    AppScreen.RESILIENT_MODULUS -> resilientModulusDao.deleteTestById(summary.reportId, currentUserId)
                    else -> {}
                }
            }
        }
    }
}
