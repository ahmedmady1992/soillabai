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
import kotlinx.coroutines.ExperimentalCoroutinesApi

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val reportDao: ReportDao,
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

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val hiddenTestTypes = setOf(AppScreen.FWD.name, AppScreen.MATERIAL_STRENGTH.name)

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
                        reportDao.searchReportsPaging("____NO_MATCH____") 
                    } else {
                        reportDao.searchReportsPaging(query)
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
            reportDao.deleteReportSummary(summary.reportId)
            val screenType = try {
                AppScreen.valueOf(summary.testType)
            } catch (_: Exception) {
                null
            }

            if (screenType != null) {
                when (screenType) {
                    AppScreen.ATTERBERG_LIMITS_TEST -> atterbergDao.deleteAtterbergReportById(summary.reportId)
                    AppScreen.SIEVE_ANALYSIS -> sieveDao.deleteSieveReportById(summary.reportId)
                    AppScreen.PROCTOR_TEST -> proctorDao.deleteProctorReportById(summary.reportId)
                    AppScreen.CBR_TEST -> cbrDao.deleteCbrReportById(summary.reportId)
                    AppScreen.FIELD_DENSITY -> sandConeDao.deleteSandConeReportById(summary.reportId)
                    AppScreen.SPECIFIC_GRAVITY -> specificGravityDao.deleteSpecificGravityReportById(summary.reportId)
                    AppScreen.AGGREGATE_SG -> aggregateReportDao.deleteAggregateSgReportById(summary.reportId)
                    AppScreen.AGGREGATE_UNIT_WEIGHT -> aggregateReportDao.deleteUnitWeightReportById(summary.reportId)
                    AppScreen.HYDROMETER -> hydrometerDao.deleteHydrometerReportById(summary.reportId)
                    AppScreen.UNCONFINED_TEST -> unconfinedTestDao.deleteUnconfinedTestReportById(summary.reportId)
                    AppScreen.DIRECT_SHEAR -> directShearDao.deleteDirectShearReportById(summary.reportId)
                    AppScreen.TRIAXIAL_TEST -> triaxialTestDao.deleteTriaxialTestReportById(summary.reportId)
                    AppScreen.CONSOLIDATION_TEST -> consolidationTestDao.deleteConsolidationTestReportById(summary.reportId)
                    AppScreen.MATERIAL_STRENGTH -> materialStrengthDao.deleteMaterialStrengthReportById(summary.reportId)
                    AppScreen.PERMEABILITY -> permeabilityDao.deletePermeabilityReportById(summary.reportId)
                    AppScreen.CLAY_LUMPS_TEST -> clayLumpsDao.deleteClayLumpsReportById(summary.reportId)
                    AppScreen.LA_ABRASION_TEST -> laAbrasionDao.deleteLAAbrasionReportById(summary.reportId)
                    AppScreen.PARTICLE_SHAPE_TEST -> particleShapeDao.deleteParticleShapeReportById(summary.reportId)
                    AppScreen.SAND_EQUIVALENT_TEST -> sandEquivalentDao.deleteSandEquivalentReportById(summary.reportId)
                    AppScreen.SOUNDNESS_TEST -> soundnessDao.deleteSoundnessReportById(summary.reportId)
                    AppScreen.DCP -> dcpDao.deleteDCPReportById(summary.reportId)
                    AppScreen.FWD -> fwdDao.deleteFWDReportById(summary.reportId)
                    AppScreen.OVERSIZE_CORRECTION -> oversizeCorrectionDao.deleteOversizeCorrectionReportById(summary.reportId)
                    AppScreen.RESILIENT_MODULUS -> resilientModulusDao.deleteResilientModulusReportById(summary.reportId)
                    else -> {}
                }
            }
        }
    }
}
