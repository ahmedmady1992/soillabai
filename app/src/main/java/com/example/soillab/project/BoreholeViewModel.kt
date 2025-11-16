package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.aggquality.LAAbrasionReport
import com.example.soillab.aggquality.ParticleShapeReport
import com.example.soillab.aggquality.SandEquivalentReport
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.Borehole

import com.example.soillab.data.IReportRepository

import com.example.soillab.dcp.DcpReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel لإدارة بيانات شاشة تفاصيل الجسّة (BoreholeDetailsScreen)
 */

// حالة واجهة المستخدم لتفاصيل الجسّة
data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

// حالة واجهة المستخدم لقائمة الاختبارات المرتبطة بالجسّة
data class BoreholeTestsState(
    val atterbergReports: List<AtterbergReport> = emptyList(),
    val sieveReports: List<SieveAnalysisReport> = emptyList(),
    val cbrReports: List<CBRReport> = emptyList(),
    val proctorReports: List<ProctorReport> = emptyList(),
    val gsReports: List<SpecificGravityReport> = emptyList(),
    val sandConeReports: List<SandConeReport> = emptyList(),
    // جودة الركام
    val laaReports: List<LAAbrasionReport> = emptyList(),
    val particleShapeReports: List<ParticleShapeReport> = emptyList(),
    val soundnessReports: List<SoundnessReport> = emptyList(),
    val clayLumpsReports: List<ClayLumpsReport> = emptyList(),
    val sandEquivalentReports: List<SandEquivalentReport> = emptyList(),
    // الاختبارات المتقدمة
    val resilientModulusReports: List<ResilientModulusReport> = emptyList(),
    val oversizeCorrectionReports: List<OversizeCorrectionReport> = emptyList(),
    // --- (إضافة جديدة) ---
    val directShearReports: List<DirectShearReport> = emptyList(),
    val unconfinedTestReports: List<UnconfinedTestReport> = emptyList(),
    val triaxialTestReports: List<TriaxialTestReport> = emptyList(),
    val consolidationTestReports: List<ConsolidationTestReport> = emptyList(),
    // --- (إضافة جديدة من المراحل 1-7) ---
    val hydrometerReports: List<HydrometerReport> = emptyList(),
    val permeabilityReports: List<PermeabilityReport> = emptyList(),
    val dcpReports: List<DcpReport> = emptyList(),
    val materialStrengthReports: List<MaterialStrengthReport> = emptyList(),
    val fwdReports: List<FwdReport> = emptyList(), // FWD مرتبط بالمشروع، لكن سنعرضه هنا
    val aggregateSgReports: List<AggregateSgReport> = emptyList(),
    val unitWeightReports: List<UnitWeightReport> = emptyList()
)

class BoreholeViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: IReportRepository
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""

    private val _uiState = MutableStateFlow(BoreholeDetailsUiState(isLoading = true))
    val uiState: StateFlow<BoreholeDetailsUiState> = _uiState.asStateFlow()

    private val _testsState = MutableStateFlow(BoreholeTestsState())
    val testsState: StateFlow<BoreholeTestsState> = _testsState.asStateFlow()

    init {
        loadBoreholeData()
    }

    private fun loadBoreholeData() {
        viewModelScope.launch {
            try {
                // أولاً: جلب بيانات الجسّة نفسها
                val borehole = repository.getBoreholeById(boreholeId)
                if (borehole != null) {
                    _uiState.value = BoreholeDetailsUiState(borehole = borehole, isLoading = false)

                    // ثانياً: بدء جمع بيانات الاختبارات المرتبطة
                    // دمج جميع الـ Flows الخاصة بالاختبارات
                    combine(
                        repository.getAtterbergReportsForBorehole(boreholeId),
                        repository.getSieveAnalysisReportsForBorehole(boreholeId),
                        repository.getCBRReportsForBorehole(boreholeId),
                        repository.getProctorReportsForBorehole(boreholeId),
                        repository.getSpecificGravityReportsForBorehole(boreholeId),
                        repository.getSandConeReportsForBorehole(boreholeId),
                        repository.getLaAbrasionReportsForBorehole(boreholeId),
                        repository.getParticleShapeReportsForBorehole(boreholeId),
                        repository.getSoundnessReportsForBorehole(boreholeId),
                        repository.getClayLumpsReportsForBorehole(boreholeId),
                        repository.getSandEquivalentReportsForBorehole(boreholeId),
                        repository.getResilientModulusReportsForBorehole(boreholeId),
                        repository.getOversizeCorrectionReportsForBorehole(boreholeId),
                        repository.getDirectShearReportsForBorehole(boreholeId),
                        repository.getUnconfinedTestReportsForBorehole(boreholeId),
                        repository.getTriaxialTestReportsForBorehole(boreholeId),
                        repository.getConsolidationTestReportsForBorehole(boreholeId),
                        repository.getHydrometerReportsForBorehole(boreholeId),
                        repository.getPermeabilityReportsForBorehole(boreholeId),
                        repository.getDcpReportsForBorehole(boreholeId),
                        repository.getMaterialStrengthReportsForBorehole(boreholeId),
                        repository.getFwdReportsForProject(borehole.projectId), // FWD مرتبط بالمشروع
                        repository.getAggregateSgReportsForBorehole(boreholeId),
                        repository.getUnitWeightReportsForBorehole(boreholeId)
                    ) { flows ->
                        _testsState.update {
                            it.copy(
                                atterbergReports = flows[0] as List<AtterbergReport>,
                                sieveReports = flows[1] as List<SieveAnalysisReport>,
                                cbrReports = flows[2] as List<CBRReport>,
                                proctorReports = flows[3] as List<ProctorReport>,
                                gsReports = flows[4] as List<SpecificGravityReport>,
                                sandConeReports = flows[5] as List<SandConeReport>,
                                laaReports = flows[6] as List<LAAbrasionReport>,
                                particleShapeReports = flows[7] as List<ParticleShapeReport>,
                                soundnessReports = flows[8] as List<SoundnessReport>,
                                clayLumpsReports = flows[9] as List<ClayLumpsReport>,
                                sandEquivalentReports = flows[10] as List<SandEquivalentReport>,
                                resilientModulusReports = flows[11] as List<ResilientModulusReport>,
                                oversizeCorrectionReports = flows[12] as List<OversizeCorrectionReport>,
                                directShearReports = flows[13] as List<DirectShearReport>,
                                unconfinedTestReports = flows[14] as List<UnconfinedTestReport>,
                                triaxialTestReports = flows[15] as List<TriaxialTestReport>,
                                consolidationTestReports = flows[16] as List<ConsolidationTestReport>,
                                hydrometerReports = flows[17] as List<HydrometerReport>,
                                permeabilityReports = flows[18] as List<PermeabilityReport>,
                                dcpReports = flows[19] as List<DcpReport>,
                                materialStrengthReports = flows[20] as List<MaterialStrengthReport>,
                                fwdReports = flows[21] as List<FwdReport>,
                                aggregateSgReports = flows[22] as List<AggregateSgReport>,
                                unitWeightReports = flows[23] as List<UnitWeightReport>
                            )
                        }
                    }.collect() // بدء التجميع

                } else {
                    _uiState.value = BoreholeDetailsUiState(isLoading = false, error = "Borehole not found")
                }
            } catch (e: Exception) {
                _uiState.value = BoreholeDetailsUiState(isLoading = false, error = e.message)
            }
        }
    }

    fun updateBorehole(name: String, depth: String, lat: String, lon: String) {
        _uiState.value.borehole?.let {
            val updatedBorehole = it.copy(
                name = name,
                depth = depth.toDoubleOrNull() ?: it.depth,
                latitude = lat.toDoubleOrNull() ?: it.latitude,
                longitude = lon.toDoubleOrNull() ?: it.longitude
            )
            viewModelScope.launch {
                repository.saveBorehole(updatedBorehole)
                // (اختياري) تحديث _uiState إذا كان Flow لا يلتقط التغيير فوراً
                _uiState.update { it.copy(borehole = updatedBorehole) }
            }
        }
    }

    // --- دوال الحذف لجميع أنواع التقارير ---

    fun deleteAtterbergReport(report: AtterbergReport) { viewModelScope.launch { repository.deleteAtterbergReport(report.id) } }
    fun deleteSieveReport(report: SieveAnalysisReport) { viewModelScope.launch { repository.deleteSieveAnalysisReport(report.id) } }
    fun deleteCBRReport(report: CBRReport) { viewModelScope.launch { repository.deleteCBRReport(report.id) } }
    fun deleteProctorReport(report: ProctorReport) { viewModelScope.launch { repository.deleteProctorReport(report.id) } }
    fun deleteGsReport(report: SpecificGravityReport) { viewModelScope.launch { repository.deleteSpecificGravityReport(report.id) } }
    fun deleteSandConeReport(report: SandConeReport) { viewModelScope.launch { repository.deleteSandConeReport(report.id) } }
    fun deleteLAAbrasionReport(report: LAAbrasionReport) { viewModelScope.launch { repository.deleteLAAbrasionReport(report.id) } }
    fun deleteParticleShapeReport(report: ParticleShapeReport) { viewModelScope.launch { repository.deleteParticleShapeReport(report.id) } }
    fun deleteSoundnessReport(report: SoundnessReport) { viewModelScope.launch { repository.deleteSoundnessReport(report.id) } }
    fun deleteClayLumpsReport(report: ClayLumpsReport) { viewModelScope.launch { repository.deleteClayLumpsReport(report.id) } }
    fun deleteSandEquivalentReport(report: SandEquivalentReport) { viewModelScope.launch { repository.deleteSandEquivalentReport(report.id) } }
    fun deleteResilientModulusReport(report: ResilientModulusReport) { viewModelScope.launch { repository.deleteResilientModulusReport(report.id) } }
    fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport) { viewModelScope.launch { repository.deleteOversizeCorrectionReport(report.id) } }
    fun deleteDirectShearReport(report: DirectShearReport) { viewModelScope.launch { repository.deleteDirectShearReport(report.id) } }
    fun deleteUnconfinedTestReport(report: UnconfinedTestReport) { viewModelScope.launch { repository.deleteUnconfinedTestReport(report.id) } }
    fun deleteTriaxialTestReport(report: TriaxialTestReport) { viewModelScope.launch { repository.deleteTriaxialTestReport(report.id) } }
    fun deleteConsolidationTestReport(report: ConsolidationTestReport) { viewModelScope.launch { repository.deleteConsolidationTestReport(report.id) } }
    fun deleteHydrometerReport(report: HydrometerReport) { viewModelScope.launch { repository.deleteHydrometerReport(report.id) } }
    fun deletePermeabilityReport(report: PermeabilityReport) { viewModelScope.launch { repository.deletePermeabilityReport(report.id) } }
    fun deleteDcpReport(report: DcpReport) { viewModelScope.launch { repository.deleteDcpReport(report.id) } }
    fun deleteMaterialStrengthReport(report: MaterialStrengthReport) { viewModelScope.launch { repository.deleteMaterialStrengthReport(report.id) } }
    fun deleteFwdReport(report: FwdReport) { viewModelScope.launch { repository.deleteFwdReport(report.id) } }
    fun deleteAggregateSgReport(report: AggregateSgReport) { viewModelScope.launch { repository.deleteAggregateSgReport(report.id) } }
    fun deleteUnitWeightReport(report: UnitWeightReport) { viewModelScope.launch { repository.deleteUnitWeightReport(report.id) } }
}