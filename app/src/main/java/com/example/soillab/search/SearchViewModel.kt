package com.example.soillab.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val results: List<ReportSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isEmpty: Boolean = false
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val reportDao: ReportDao
) : ViewModel() {

    private val _query = MutableStateFlow("")

    @OptIn(FlowPreview::class)
    val uiState: StateFlow<SearchUiState> = _query
        .debounce(300) // انتظار 300ms بعد الكتابة لتقليل الاستعلامات
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(SearchUiState())
            } else {
                reportDao.searchReports(query)
                    .map { results ->
                        SearchUiState(
                            query = query,
                            results = results,
                            isEmpty = results.isEmpty(),
                            isLoading = false
                        )
                    }
                    .onStart { emit(SearchUiState(query = query, isLoading = true)) }
            }
        }
        .stateIn(
            viewModelScope,
            kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
            SearchUiState()
        )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    // دالة الحذف (يمكن استخدامها في نتائج البحث أيضاً)
    fun deleteReport(summary: ReportSummary) {
        viewModelScope.launch {
            reportDao.deleteReportSummary(summary.reportId)

            // حذف التفاصيل (نفس الـ Switch Case المستخدم سابقاً)
            when (summary.testType) {
                AppScreen.ATTERBERG_LIMITS_TEST.name -> reportDao.deleteAtterbergReportById(summary.reportId)
                AppScreen.SIEVE_ANALYSIS.name -> reportDao.deleteSieveReportById(summary.reportId)
                AppScreen.PROCTOR_TEST.name -> reportDao.deleteProctorReportById(summary.reportId)
                AppScreen.CBR_TEST.name -> reportDao.deleteCbrReportById(summary.reportId)
                AppScreen.FIELD_DENSITY.name -> reportDao.deleteSandConeReportById(summary.reportId)
                AppScreen.SPECIFIC_GRAVITY.name -> reportDao.deleteSpecificGravityReportById(summary.reportId)
                AppScreen.AGGREGATE_SG.name -> reportDao.deleteAggregateSgReportById(summary.reportId)
                AppScreen.AGGREGATE_UNIT_WEIGHT.name -> reportDao.deleteUnitWeightReportById(summary.reportId)
                AppScreen.HYDROMETER.name -> reportDao.deleteHydrometerReportById(summary.reportId)
                AppScreen.UNCONFINED_TEST.name -> reportDao.deleteUnconfinedReportById(summary.reportId)
                AppScreen.DIRECT_SHEAR.name -> reportDao.deleteDirectShearReportById(summary.reportId)
                AppScreen.TRIAXIAL_TEST.name -> reportDao.deleteTriaxialReportById(summary.reportId)
                AppScreen.CONSOLIDATION_TEST.name -> reportDao.deleteConsolidationReportById(summary.reportId)
                AppScreen.MATERIAL_STRENGTH.name -> reportDao.deleteMaterialStrengthReportById(summary.reportId)
                AppScreen.PERMEABILITY.name -> reportDao.deletePermeabilityReportById(summary.reportId)
                AppScreen.CLAY_LUMPS_TEST.name -> reportDao.deleteClayLumpsReportById(summary.reportId)
                AppScreen.LA_ABRASION_TEST.name -> reportDao.deleteLAAbrasionReportById(summary.reportId)
                AppScreen.PARTICLE_SHAPE_TEST.name -> reportDao.deleteParticleShapeReportById(summary.reportId)
                AppScreen.SAND_EQUIVALENT_TEST.name -> reportDao.deleteSandEquivalentReportById(summary.reportId)
                AppScreen.SOUNDNESS_TEST.name -> reportDao.deleteSoundnessReportById(summary.reportId)
                AppScreen.DCP.name -> reportDao.deleteDCPReportById(summary.reportId)
                AppScreen.FWD.name -> reportDao.deleteFWDReportById(summary.reportId)
                AppScreen.OVERSIZE_CORRECTION.name -> reportDao.deleteOversizeCorrectionReportById(summary.reportId)
                AppScreen.RESILIENT_MODULUS.name -> reportDao.deleteResilientModulusReportById(summary.reportId)
                else -> {}
            }
        }
    }
}