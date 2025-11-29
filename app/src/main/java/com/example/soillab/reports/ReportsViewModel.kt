package com.example.soillab.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportsHubUiState(
    val recentReports: List<ReportSummary> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val reportDao: ReportDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsHubUiState())
    val uiState: StateFlow<ReportsHubUiState> = _uiState.asStateFlow()

    init {
        loadRecentReports()
    }

    private fun loadRecentReports() {
        viewModelScope.launch {
            // نراقب جدول الملخصات فقط - سريع جداً
            reportDao.getAllRecentSummaries().collect { summaries ->
                _uiState.value = ReportsHubUiState(
                    recentReports = summaries,
                    isLoading = false
                )
            }
        }
    }

    // دالة حذف التقرير (نفس المنطق الموحد)
    fun deleteReport(summary: ReportSummary) {
        viewModelScope.launch {
            reportDao.deleteReportSummary(summary.reportId)

            // حذف التفاصيل بناءً على النوع
            // تحويل اسم الـ Enum النصي المخزن في قاعدة البيانات إلى كائن Enum
            val screenType = try {
                AppScreen.valueOf(summary.testType)
            } catch (_: Exception) {
                null
            }

            if (screenType != null) {
                when (screenType) {
                    AppScreen.ATTERBERG_LIMITS_TEST -> reportDao.deleteAtterbergReportById(summary.reportId)
                    AppScreen.SIEVE_ANALYSIS -> reportDao.deleteSieveReportById(summary.reportId)
                    AppScreen.PROCTOR_TEST -> reportDao.deleteProctorReportById(summary.reportId)
                    AppScreen.CBR_TEST -> reportDao.deleteCbrReportById(summary.reportId)
                    AppScreen.FIELD_DENSITY -> reportDao.deleteSandConeReportById(summary.reportId)
                    AppScreen.SPECIFIC_GRAVITY -> reportDao.deleteSpecificGravityReportById(summary.reportId)
                    AppScreen.AGGREGATE_SG -> reportDao.deleteAggregateSgReportById(summary.reportId)
                    AppScreen.AGGREGATE_UNIT_WEIGHT -> reportDao.deleteUnitWeightReportById(summary.reportId)
                    AppScreen.HYDROMETER -> reportDao.deleteHydrometerReportById(summary.reportId)
                    AppScreen.UNCONFINED_TEST -> reportDao.deleteUnconfinedReportById(summary.reportId)
                    AppScreen.DIRECT_SHEAR -> reportDao.deleteDirectShearReportById(summary.reportId)
                    AppScreen.TRIAXIAL_TEST -> reportDao.deleteTriaxialReportById(summary.reportId)
                    AppScreen.CONSOLIDATION_TEST -> reportDao.deleteConsolidationReportById(summary.reportId)
                    AppScreen.MATERIAL_STRENGTH -> reportDao.deleteMaterialStrengthReportById(summary.reportId)
                    AppScreen.PERMEABILITY -> reportDao.deletePermeabilityReportById(summary.reportId)
                    AppScreen.CLAY_LUMPS_TEST -> reportDao.deleteClayLumpsReportById(summary.reportId)
                    AppScreen.LA_ABRASION_TEST -> reportDao.deleteLAAbrasionReportById(summary.reportId)
                    AppScreen.PARTICLE_SHAPE_TEST -> reportDao.deleteParticleShapeReportById(summary.reportId)
                    AppScreen.SAND_EQUIVALENT_TEST -> reportDao.deleteSandEquivalentReportById(summary.reportId)
                    AppScreen.SOUNDNESS_TEST -> reportDao.deleteSoundnessReportById(summary.reportId)
                    AppScreen.DCP -> reportDao.deleteDCPReportById(summary.reportId)
                    AppScreen.FWD -> reportDao.deleteFWDReportById(summary.reportId)
                    AppScreen.OVERSIZE_CORRECTION -> reportDao.deleteOversizeCorrectionReportById(summary.reportId)
                    AppScreen.RESILIENT_MODULUS -> reportDao.deleteResilientModulusReportById(summary.reportId)
                    else -> {}
                }
            }
        }
    }
}