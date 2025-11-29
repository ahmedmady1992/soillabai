package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * BoreholeDetailsUiState
 * حالة الواجهة المبسطة. تحتوي فقط على الجسّة وقائمة الملخصات (ReportSummaries).
 * هذا التصميم يضمن أداءً عالياً جداً مقارنة بالتصميم القديم.
 */
data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val reports: List<ReportSummary> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class BoreholeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reportDao: ReportDao
) : ViewModel() {

    // استخراج معرف الجسّة من الـ Arguments
    private val boreholeId: String = checkNotNull(savedStateHandle["boreholeId"])

    private val _uiState = MutableStateFlow(BoreholeDetailsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadBoreholeData()
    }

    /**
     * loadBoreholeData
     * يقوم بدمج (Combine) تدفق بيانات الجسّة مع تدفق جدول الملخصات فقط.
     * هذا التغيير يقلل الحمل على الذاكرة والمعالج بشكل كبير.
     */
    private fun loadBoreholeData() {
        viewModelScope.launch {
            combine(
                reportDao.getBoreholeFlow(boreholeId),
                reportDao.getReportSummariesForBorehole(boreholeId)
            ) { borehole, summaries ->
                if (borehole == null) {
                    BoreholeDetailsUiState(isLoading = false)
                } else {
                    BoreholeDetailsUiState(
                        borehole = borehole,
                        reports = summaries,
                        isLoading = false
                    )
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    /**
     * updateBorehole
     * دالة لتحديث بيانات الجسّة الأساسية (الاسم، العمق، الموقع).
     */
    fun updateBorehole(name: String, depth: String, lat: String, lon: String) {
        val currentBorehole = _uiState.value.borehole ?: return

        val updatedBorehole = currentBorehole.copy(
            name = name,
            depth = depth.toDoubleOrNull() ?: currentBorehole.depth,
            latitude = lat.toDoubleOrNull() ?: currentBorehole.latitude,
            longitude = lon.toDoubleOrNull() ?: currentBorehole.longitude
        )

        viewModelScope.launch {
            reportDao.updateBorehole(updatedBorehole)
        }
    }

    /**
     * deleteReport
     * دالة الحذف المركزية. تقوم بحذف السجل من جدول الملخصات ومن الجدول التفصيلي.
     * تم مراجعة أسماء الدوال لتتطابق مع ReportDao.kt بدقة.
     */
    fun deleteReport(summary: ReportSummary) {
        viewModelScope.launch {
            // 1. حذف الملخص (يخفي التقرير من القائمة فوراً)
            reportDao.deleteReportSummary(summary.reportId)

            // 2. حذف التقرير الأصلي من قاعدة البيانات (تنظيف البيانات)
            when (summary.testType) {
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
                // انتبه: الدوال التالية تستخدم الأحرف الكبيرة في DAO (DCP, FWD)
                AppScreen.DCP -> reportDao.deleteDCPReportById(summary.reportId)
                AppScreen.FWD -> reportDao.deleteFWDReportById(summary.reportId)
                AppScreen.OVERSIZE_CORRECTION -> reportDao.deleteOversizeCorrectionReportById(summary.reportId)
                AppScreen.RESILIENT_MODULUS -> reportDao.deleteResilientModulusReportById(summary.reportId)
                else -> { /* لا يوجد إجراء للأنواع غير المعرفة */ }
            }
        }
    }
}