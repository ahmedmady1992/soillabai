package com.example.soillab.project

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao // ✅ استخدام ReportDao مباشرة لتبسيط الوصول لجميع الجداول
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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BoreholeDetailsUiState(
    val borehole: Borehole? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

data class BoreholeTestsState(
    val atterbergReports: List<AtterbergReport> = emptyList(),
    val sieveReports: List<SieveAnalysisReport> = emptyList(),
    val cbrReports: List<CBRReport> = emptyList(),
    val proctorReports: List<ProctorReport> = emptyList(),
    val gsReports: List<SpecificGravityReport> = emptyList(),
    val sandConeReports: List<SandConeReport> = emptyList(),
    val laaReports: List<LAAbrasionReport> = emptyList(),
    val particleShapeReports: List<ParticleShapeReport> = emptyList(),
    val soundnessReports: List<SoundnessReport> = emptyList(),
    val clayLumpsReports: List<ClayLumpsReport> = emptyList(),
    val sandEquivalentReports: List<SandEquivalentReport> = emptyList(),
    val resilientModulusReports: List<ResilientModulusReport> = emptyList(),
    val oversizeCorrectionReports: List<OversizeCorrectionReport> = emptyList(),
    val directShearReports: List<DirectShearReport> = emptyList(),
    val unconfinedTestReports: List<UnconfinedTestReport> = emptyList(),
    val triaxialTestReports: List<TriaxialTestReport> = emptyList(),
    val consolidationTestReports: List<ConsolidationTestReport> = emptyList(),
    val hydrometerReports: List<HydrometerReport> = emptyList(),
    val permeabilityReports: List<PermeabilityReport> = emptyList(),
    val dcpReports: List<DcpReport> = emptyList(),
    val materialStrengthReports: List<MaterialStrengthReport> = emptyList(),
    val fwdReports: List<FwdReport> = emptyList(),
    val aggregateSgReports: List<AggregateSgReport> = emptyList(),
    val unitWeightReports: List<UnitWeightReport> = emptyList()
)

@HiltViewModel
class BoreholeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reportDao: ReportDao // ✅ حقن DAO مباشرة لتقليل تعقيد الكود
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
                // 1. جلب الجسّة
                val borehole = reportDao.getBoreholeById(boreholeId)
                if (borehole != null) {
                    _uiState.value = BoreholeDetailsUiState(borehole = borehole, isLoading = false)

                    // 2. دمج جميع الـ Flows الخاصة بتقارير الاختبارات
                    // ملاحظة: استخدام DAO مباشرة لأن جميع دوال get...ForBorehole موجودة هناك
                    combine(
                        reportDao.getAtterbergReportsForBorehole(boreholeId),
                        reportDao.getSieveAnalysisReportsForBorehole(boreholeId),
                        reportDao.getCBRReportsForBorehole(boreholeId),
                        reportDao.getProctorReportsForBorehole(boreholeId),
                        reportDao.getSpecificGravityReportsForBorehole(boreholeId),
                        reportDao.getSandConeReportsForBorehole(boreholeId),
                        reportDao.getLaAbrasionReportsForBorehole(boreholeId),
                        reportDao.getParticleShapeReportsForBorehole(boreholeId),
                        reportDao.getSoundnessReportsForBorehole(boreholeId),
                        reportDao.getClayLumpsReportsForBorehole(boreholeId),
                        reportDao.getSandEquivalentReportsForBorehole(boreholeId),
                        reportDao.getResilientModulusReportsForBorehole(boreholeId),
                        reportDao.getOversizeCorrectionReportsForBorehole(boreholeId),
                        reportDao.getDirectShearReportsForBorehole(boreholeId),
                        reportDao.getUnconfinedTestReportsForBorehole(boreholeId),
                        reportDao.getTriaxialTestReportsForBorehole(boreholeId),
                        reportDao.getConsolidationTestReportsForBorehole(boreholeId),
                        reportDao.getHydrometerReportsForBorehole(boreholeId),
                        reportDao.getPermeabilityReportsForBorehole(boreholeId),
                        reportDao.getDcpReportsForBorehole(boreholeId),
                        reportDao.getMaterialStrengthReportsForBorehole(boreholeId),
                        // FWD مرتبط بالمشروع
                        reportDao.getFwdReportsForProject(borehole.projectId),
                        reportDao.getAggregateSgReportsForBorehole(boreholeId),
                        reportDao.getUnitWeightReportsForBorehole(boreholeId)
                    ) { flows ->
                        // تحديث الحالة بالقوائم المدمجة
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
                    }.collect()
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
                reportDao.updateBorehole(updatedBorehole)
                _uiState.update { s -> s.copy(borehole = updatedBorehole) }
            }
        }
    }

    // --- Delete Methods (Using DAO directly) ---
    fun deleteAtterbergReport(report: AtterbergReport) { viewModelScope.launch { reportDao.deleteAtterbergReport(report) } }
    fun deleteSieveReport(report: SieveAnalysisReport) { viewModelScope.launch { reportDao.deleteSieveAnalysisReport(report) } }
    fun deleteCBRReport(report: CBRReport) { viewModelScope.launch { reportDao.deleteCbrReport(report) } }
    fun deleteProctorReport(report: ProctorReport) { viewModelScope.launch { reportDao.deleteProctorReport(report) } }
    fun deleteGsReport(report: SpecificGravityReport) { viewModelScope.launch { reportDao.deleteSpecificGravityReport(report) } }
    fun deleteSandConeReport(report: SandConeReport) { viewModelScope.launch { reportDao.deleteSandConeReport(report) } }
    fun deleteLAAbrasionReport(report: LAAbrasionReport) { viewModelScope.launch { reportDao.deleteLAAbrasionReport(report) } }
    fun deleteParticleShapeReport(report: ParticleShapeReport) { viewModelScope.launch { reportDao.deleteParticleShapeReport(report) } }
    fun deleteSoundnessReport(report: SoundnessReport) { viewModelScope.launch { reportDao.deleteSoundnessReport(report) } }
    fun deleteClayLumpsReport(report: ClayLumpsReport) { viewModelScope.launch { reportDao.deleteClayLumpsReport(report) } }
    fun deleteSandEquivalentReport(report: SandEquivalentReport) { viewModelScope.launch { reportDao.deleteSandEquivalentReport(report) } }
    fun deleteResilientModulusReport(report: ResilientModulusReport) { viewModelScope.launch { reportDao.deleteResilientModulusReport(report) } }
    fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport) { viewModelScope.launch { reportDao.deleteOversizeCorrectionReport(report) } }
    fun deleteDirectShearReport(report: DirectShearReport) { viewModelScope.launch { reportDao.deleteDirectShearReport(report) } }
    fun deleteUnconfinedTestReport(report: UnconfinedTestReport) { viewModelScope.launch { reportDao.deleteUnconfinedTestReport(report) } }
    fun deleteTriaxialTestReport(report: TriaxialTestReport) { viewModelScope.launch { reportDao.deleteTriaxialTestReport(report) } }
    fun deleteConsolidationTestReport(report: ConsolidationTestReport) { viewModelScope.launch { reportDao.deleteConsolidationTestReport(report) } }
    fun deleteHydrometerReport(report: HydrometerReport) { viewModelScope.launch { reportDao.deleteHydrometerReport(report) } }
    fun deletePermeabilityReport(report: PermeabilityReport) { viewModelScope.launch { reportDao.deletePermeabilityReport(report) } }
    fun deleteDcpReport(report: DcpReport) { viewModelScope.launch { reportDao.deleteDcpReport(report) } }
    fun deleteMaterialStrengthReport(report: MaterialStrengthReport) { viewModelScope.launch { reportDao.deleteMaterialStrengthReport(report) } }
    fun deleteFwdReport(report: FwdReport) { viewModelScope.launch { reportDao.deleteFwdReport(report) } }
    fun deleteAggregateSgReport(report: AggregateSgReport) { viewModelScope.launch { reportDao.deleteAggregateSgReport(report) } }
    fun deleteUnitWeightReport(report: UnitWeightReport) { viewModelScope.launch { reportDao.deleteUnitWeightReport(report) } }
}