package com.example.soillab.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// Import all specific DAOs
import com.example.soillab.data.AtterbergDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.ProctorDao
import com.example.soillab.data.CbrDao
import com.example.soillab.data.SandConeDao
import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.data.AggregateReportDao
import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.UnconfinedTestDao
import com.example.soillab.data.DirectShearDao
import com.example.soillab.data.TriaxialTestDao
import com.example.soillab.data.ConsolidationTestDao
import com.example.soillab.data.PermeabilityDao
import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.data.FwdDao
import com.example.soillab.data.OversizeCorrectionDao
import com.example.soillab.data.LaAbrasionDao
import com.example.soillab.data.ParticleShapeDao
import com.example.soillab.data.SoundnessDao
import com.example.soillab.data.ClayLumpsDao
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.DcpDao
import com.example.soillab.ui.auth.UserManager
import kotlinx.coroutines.ExperimentalCoroutinesApi

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val reportDao: ReportDao,
    private val reportSummaryDao: com.example.soillab.data.ReportSummaryDao,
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
    private val dcpDao: DcpDao
) : ViewModel() {

    private val currentUserId: String
        get() = userManager.userId ?: ""

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val asphaltTests = setOf(
        "MARSHALL_TEST", "MARSHALL_DESIGN", "EXTRACTION_TEST", "GMM_TEST", 
        "SGC_TEST", "CORE_DENSITY", "SPRAY_RATE", "TSR_TEST", "EXTRACTED_SIEVE"
    )

    private val hiddenTestTypes = setOf(AppScreen.FWD.name, AppScreen.MATERIAL_STRENGTH.name) + asphaltTests

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val searchResults: Flow<PagingData<ReportSummary>> = _query
        .debounce(300)
        .flatMapLatest { query ->
            Pager(
                config = PagingConfig(
                    pageSize = 20,
                    enablePlaceholders = false,
                    initialLoadSize = 20
                ),
                pagingSourceFactory = {
                    if (query.isBlank()) {
                        // نعيد قائمة فارغة إذا كان البحث فارغاً (أو يمكن إعادة كل النتائج)
                        reportSummaryDao.searchReportsPaging("____NO_MATCH____", currentUserId) 
                    } else {
                        reportSummaryDao.searchReportsPaging(query, currentUserId)
                    }
                }
            ).flow
        }
        .map { pagingData ->
            pagingData.filter { it.testType !in hiddenTestTypes }
        }
        .cachedIn(viewModelScope)

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun deleteReport(summary: ReportSummary) {
        viewModelScope.launch {
            reportSummaryDao.deleteReportSummary(summary.reportId, currentUserId)
            val screenType = try {
                AppScreen.valueOf(summary.testType)
            } catch (_: Exception) {
                null
            }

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
