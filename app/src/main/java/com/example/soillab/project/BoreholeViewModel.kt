package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
// Removed redundant import: import com.example.soillab.project.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

// Import all specific DAOs
import com.example.soillab.data.AtterbergDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.ProctorDao
import com.example.soillab.data.CbrDao
import com.example.soillab.data.SandConeDao
import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.data.AggregateReportDao // Assuming this handles AggregateSgReport and UnitWeightReport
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
import com.example.soillab.data.DcpDao
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.ProjectDao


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
    private val reportDao: ReportDao, // For general report summaries
    private val projectDao: ProjectDao, // For boreholes
    private val atterbergDao: AtterbergDao,
    private val sieveDao: SieveDao,
    private val proctorDao: ProctorDao,
    private val cbrDao: CbrDao,
    private val sandConeDao: SandConeDao,
    private val specificGravityDao: SpecificGravityDao,
    private val aggregateReportDao: AggregateReportDao, // For Aggregate SG and Unit Weight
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
                projectDao.getBoreholeFlow(boreholeId),
                reportDao.getReportSummariesForBorehole(boreholeId)
            ) { borehole: Borehole?, summaries: List<ReportSummary> -> // Explicitly define types here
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
            boreholeName = name,
            depth = depth.toDoubleOrNull() ?: currentBorehole.depth,
            latitude = lat.toDoubleOrNull() ?: currentBorehole.latitude,
            longitude = lon.toDoubleOrNull() ?: currentBorehole.longitude
        )

        viewModelScope.launch {
            projectDao.updateBorehole(updatedBorehole)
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
                AppScreen.ATTERBERG_LIMITS_TEST.name -> atterbergDao.deleteAtterbergReportById(summary.reportId)
                AppScreen.SIEVE_ANALYSIS.name -> sieveDao.deleteSieveReportById(summary.reportId)
                AppScreen.PROCTOR_TEST.name -> proctorDao.deleteProctorReportById(summary.reportId)
                AppScreen.CBR_TEST.name -> cbrDao.deleteCbrReportById(summary.reportId)
                AppScreen.FIELD_DENSITY.name -> sandConeDao.deleteSandConeReportById(summary.reportId)
                AppScreen.SPECIFIC_GRAVITY.name -> specificGravityDao.deleteSpecificGravityReportById(summary.reportId)
                AppScreen.AGGREGATE_SG.name -> aggregateReportDao.deleteAggregateSgReportById(summary.reportId)
                AppScreen.AGGREGATE_UNIT_WEIGHT.name -> aggregateReportDao.deleteUnitWeightReportById(summary.reportId)
                AppScreen.HYDROMETER.name -> hydrometerDao.deleteHydrometerReportById(summary.reportId)
                AppScreen.UNCONFINED_TEST.name -> unconfinedTestDao.deleteUnconfinedTestReportById(summary.reportId)
                AppScreen.DIRECT_SHEAR.name -> directShearDao.deleteDirectShearReportById(summary.reportId)
                AppScreen.TRIAXIAL_TEST.name -> triaxialTestDao.deleteTriaxialTestReportById(summary.reportId)
                AppScreen.CONSOLIDATION_TEST.name -> consolidationTestDao.deleteConsolidationTestReportById(summary.reportId)
                AppScreen.MATERIAL_STRENGTH.name -> materialStrengthDao.deleteMaterialStrengthReportById(summary.reportId)
                AppScreen.PERMEABILITY.name -> permeabilityDao.deletePermeabilityReportById(summary.reportId)
                AppScreen.CLAY_LUMPS_TEST.name -> clayLumpsDao.deleteClayLumpsReportById(summary.reportId)
                AppScreen.LA_ABRASION_TEST.name -> laAbrasionDao.deleteLAAbrasionReportById(summary.reportId)
                AppScreen.PARTICLE_SHAPE_TEST.name -> particleShapeDao.deleteParticleShapeReportById(summary.reportId)
                AppScreen.SAND_EQUIVALENT_TEST.name -> sandEquivalentDao.deleteSandEquivalentReportById(summary.reportId)
                AppScreen.SOUNDNESS_TEST.name -> soundnessDao.deleteSoundnessReportById(summary.reportId)
                // انتبه: الدوال التالية تستخدم الأحرف الكبيرة في DAO (DCP, FWD)
                AppScreen.DCP.name -> dcpDao.deleteDCPReportById(summary.reportId)
                AppScreen.FWD.name -> fwdDao.deleteFWDReportById(summary.reportId)
                AppScreen.OVERSIZE_CORRECTION.name -> oversizeCorrectionDao.deleteOversizeCorrectionReportById(summary.reportId)
                AppScreen.RESILIENT_MODULUS.name -> resilientModulusDao.deleteResilientModulusReportById(summary.reportId)
                else -> { /* لا يوجد إجراء للأنواع غير المعرفة */ }
            }
        }
    }
}
